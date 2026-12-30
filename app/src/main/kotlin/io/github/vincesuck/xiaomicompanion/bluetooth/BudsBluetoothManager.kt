package io.github.vincesuck.xiaomicompanion.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.util.Log
import io.github.vincesuck.xiaomicompanion.device.AncMode
import io.github.vincesuck.xiaomicompanion.device.BatteryInfo
import io.github.vincesuck.xiaomicompanion.device.BudsConfig
import io.github.vincesuck.xiaomicompanion.device.DeviceProfile
import io.github.vincesuck.xiaomicompanion.device.DeviceProfiles
import io.github.vincesuck.xiaomicompanion.device.EqBand
import io.github.vincesuck.xiaomicompanion.device.GestureType
import io.github.vincesuck.xiaomicompanion.protocol.XiaomiProtocol
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.UUID

/**
 * Owns the Bluetooth Classic RFCOMM control connection to a pair of
 * Xiaomi/Redmi earbuds and exposes connection, battery and ANC state as
 * [StateFlow]s.
 *
 * The Xiaomi control socket (SPP UUID `0000fd2d-...`) can normally be opened
 * by only one app at a time. If the Xiaomi Earbuds companion app (or another
 * controller) holds the socket, connecting fails with a clear error message.
 * The widget releases the socket shortly after an action so the companion app
 * can take over again; the app releases it when sent to the background.
 */
@SuppressLint("MissingPermission")
class BudsBluetoothManager private constructor(
    context: Context,
    val device: BluetoothDevice
) {
    enum class ConnectionState {
        DISCONNECTED,
        CONNECTING,
        AUTHENTICATING,
        CONNECTED
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectMutex = Mutex()
    private val stateLock = Any()
    private val writeLock = Any()
    private val random = SecureRandom()
    private val serviceUuid = UUID.fromString(XiaomiProtocol.SERVICE_UUID)
    private val adapter: BluetoothAdapter? =
        (context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    @Volatile
    private var socket: BluetoothSocket? = null
    @Volatile
    private var inputStream: InputStream? = null
    @Volatile
    private var outputStream: OutputStream? = null
    @Volatile
    private var releaseJob: Job? = null

    // All fields below are guarded by stateLock unless marked volatile.
    private var sessionId = 0
    private var sequenceNumber = 0
    @Volatile
    private var authenticated = false
    @Volatile
    private var shutdown = false
    private val pendingResponses = mutableMapOf<Int, CompletableDeferred<XiaomiProtocol.Message?>>()

    // Authentication state.
    private var authDeadlineMs = 0L
    private var authStartFrame: ByteArray? = null
    private var authPending = false
    private var authNextRetryMs = 0L
    private var authConfirmSent = false
    private var authConfirmPending = false
    private var authConfirmFrame: ByteArray? = null
    private var authNextConfirmRetryMs = 0L
    private var answeredPeerChallenge = false
    private var authFailureReason: String? = null
    private var authFramesSeen = 0
    private var authBytesSeen = 0
    private var ancUpdateVersion = 0L

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryInfo = MutableStateFlow(BatteryInfo())
    val batteryInfo: StateFlow<BatteryInfo> = _batteryInfo.asStateFlow()

    private val _ancMode = MutableStateFlow(AncMode.OFF)
    val ancMode: StateFlow<AncMode> = _ancMode.asStateFlow()

    private val _deviceInfo = MutableStateFlow(XiaomiProtocol.DeviceInfo())
    val deviceInfo: StateFlow<XiaomiProtocol.DeviceInfo> = _deviceInfo.asStateFlow()

    private val _config = MutableStateFlow(BudsConfig())
    val config: StateFlow<BudsConfig> = _config.asStateFlow()

    private val _wearing = MutableStateFlow<Boolean?>(null)
    val wearing: StateFlow<Boolean?> = _wearing.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    val profile: DeviceProfile
        get() = DeviceProfiles.match(displayName)

    val displayName: String
        get() = try {
            device.name?.takeIf { it.isNotBlank() } ?: "REDMI Buds"
        } catch (e: SecurityException) {
            "REDMI Buds"
        }

    val isConnected: Boolean
        get() = _connectionState.value == ConnectionState.CONNECTED

    private val isShutdown: Boolean
        get() = shutdown

    /** Starts a connection without suspending. */
    fun connectAsync() {
        scope.launch { connect() }
    }

    /** Connects, authenticates and performs the initial device queries. */
    suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        cancelScheduledRelease()
        connectMutex.withLock { connectInternal() }
    }

    private suspend fun connectInternal(): Boolean {
        synchronized(stateLock) {
            if (shutdown) return false
            if (authenticated && _connectionState.value == ConnectionState.CONNECTED) return true
        }

        // Drop any stale socket before opening a fresh control channel.
        cleanupConnection()
        val session: Int
        synchronized(stateLock) {
            if (shutdown) return false
            session = ++sessionId
        }
        _connectionState.value = ConnectionState.CONNECTING
        _lastError.value = null

        val newSocket: BluetoothSocket = try {
            openSocket(session)
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed", e)
            cleanupConnection(session, friendlyError(e))
            return false
        }

        val input: InputStream
        val output: OutputStream
        try {
            input = newSocket.inputStream
            output = newSocket.outputStream
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open socket streams", e)
            cleanupConnection(session, friendlyError(e))
            return false
        }

        synchronized(stateLock) {
            if (shutdown || sessionId != session) {
                closeQuietly(newSocket)
                return false
            }
            inputStream = input
            outputStream = output
            _connectionState.value = ConnectionState.AUTHENTICATING
            val now = nowMs()
            val challenge = ByteArray(XiaomiProtocol.AUTH_CHALLENGE_SIZE).also(random::nextBytes)
            val startSeq = nextSequenceLocked()
            val startBytes = XiaomiProtocol.encode(
                XiaomiProtocol.encodeStartAuthentication(startSeq, challenge)
            )
            authStartFrame = startBytes
            authPending = true
            authNextRetryMs = now + AUTH_CHALLENGE_RETRY_MS
            authDeadlineMs = now + AUTH_TOTAL_TIMEOUT_MS
            authConfirmSent = false
            authConfirmPending = false
            authConfirmFrame = null
            answeredPeerChallenge = false
            authFailureReason = null
            authFramesSeen = 0
            authBytesSeen = 0
        }
        Log.d(TAG, "Opening control channel to ${device.address}")
        startReader(session, input)
        sendBytes(authStartFrame ?: ByteArray(0))

        // Wait for the mutual SAFER+ handshake handled by the reader thread.
        while (true) {
            delay(100)
            var frameToSend: ByteArray? = null
            var doneOk = false
            var failure: String? = null
            var stale = false

            synchronized(stateLock) {
                when {
                    shutdown || sessionId != session -> stale = true
                    authenticated -> doneOk = true
                    authFailureReason != null -> failure = authFailureReason
                    else -> {
                        val now = nowMs()
                        if (now >= authDeadlineMs) {
                            val detail = when {
                                authBytesSeen == 0 -> "no reply from earbuds"
                                authFramesSeen == 0 ->
                                    "$authBytesSeen byte(s) received, no valid frame"
                                else -> "$authFramesSeen frame(s) received, handshake incomplete"
                            }
                            failure = "Authentication timed out ($detail). Close the Xiaomi " +
                                "Earbuds app (the control socket allows only one app at a time) " +
                                "and make sure the buds are awake and nearby, then retry."
                        } else if (authPending && now >= authNextRetryMs) {
                            frameToSend = authStartFrame
                            authNextRetryMs = now + AUTH_CHALLENGE_RETRY_MS
                        } else if (authConfirmPending && now >= authNextConfirmRetryMs) {
                            frameToSend = authConfirmFrame
                            authNextConfirmRetryMs = now + AUTH_CONFIRM_RETRY_MS
                        }
                    }
                }
            }

            frameToSend?.let { sendBytes(it) }
            if (stale) return false
            if (doneOk) break
            if (failure != null) {
                cleanupConnection(session, failure)
                return false
            }
        }

        synchronized(stateLock) {
            if (sessionId != session || shutdown) return false
            _connectionState.value = ConnectionState.CONNECTED
            _lastError.value = null
        }
        Log.d(TAG, "Authenticated with ${device.address}")

        // Best effort initial state fetch; async REPORT_STATUS pushes also update state.
        coroutineScope {
            val info = async {
                requestAndAwait({ XiaomiProtocol.encodeGetDeviceInfo(it) }, INITIAL_QUERY_TIMEOUT_MS)
            }
            val runInfo = async {
                requestAndAwait({ XiaomiProtocol.encodeGetDeviceRunInfo(it) }, INITIAL_QUERY_TIMEOUT_MS)
            }
            info.await()
            runInfo.await()
        }
        fetchConfigs()

        return synchronized(stateLock) { sessionId == session && authenticated && !shutdown }
    }

    private fun openSocket(session: Int): BluetoothSocket {
        try {
            adapter?.cancelDiscovery()
        } catch (_: Exception) {
        }

        val candidates = mutableListOf<() -> BluetoothSocket>()
        // The buds expose a custom SPP-like service without requiring a bonded
        // authenticated link; on Samsung/Android 14+ the secure variant can
        // time out while the insecure variant connects immediately.
        candidates += { device.createInsecureRfcommSocketToServiceRecord(serviceUuid) }
        candidates += { device.createRfcommSocketToServiceRecord(serviceUuid) }
        // Official-app fallback probe list: standard SPP, then XiaoAI UUID.
        for (fallbackUuid in listOf(XiaomiProtocol.SERVICE_UUID_SPP, XiaomiProtocol.SERVICE_UUID_XIAOAI)) {
            val uuid = java.util.UUID.fromString(fallbackUuid)
            candidates += { device.createInsecureRfcommSocketToServiceRecord(uuid) }
            candidates += { device.createRfcommSocketToServiceRecord(uuid) }
        }
        // Legacy Android fallback for RFCOMM channel 1 when SDP fails.
        candidates += {
            @Suppress("UNCHECKED_CAST")
            device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                .invoke(device, 1) as BluetoothSocket
        }

        var lastError: Exception? = null
        candidates.forEachIndexed { index, create ->
            val candidate = try {
                create()
            } catch (e: Exception) {
                Log.w(TAG, "Socket strategy $index unavailable", e)
                lastError = e
                return@forEachIndexed
            }
            synchronized(stateLock) {
                if (shutdown || sessionId != session) {
                    closeQuietly(candidate)
                    throw IOException("Connection cancelled")
                }
                socket = candidate
            }
            try {
                candidate.connect()
                Log.d(TAG, "Socket strategy $index connected")
                return candidate
            } catch (e: Exception) {
                Log.w(TAG, "Socket strategy $index failed: ${e.message}", e)
                lastError = e
                closeQuietly(candidate)
                synchronized(stateLock) {
                    if (socket === candidate) socket = null
                }
            }
        }
        throw lastError ?: IOException("Could not open the RFCOMM control socket")
    }

    private fun startReader(session: Int, input: InputStream) {
        val thread = Thread {
            val decoder = XiaomiProtocol.FrameDecoder()
            val buffer = ByteArray(1024)
            try {
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) throw IOException("Connection closed by earbuds")
                    if (count == 0) continue
                    val chunk = buffer.copyOf(count)
                    synchronized(stateLock) { authBytesSeen += count }
                    for (message in decoder.push(chunk)) {
                        if (!isCurrentSession(session)) return@Thread
                        synchronized(stateLock) { authFramesSeen++ }
                        Log.d(
                            TAG,
                            "RX type=%02X opcode=%02X seq=%02X len=%d payload=%s".format(
                                message.type,
                                message.opcode,
                                message.sequence,
                                message.payload.size,
                                message.payload.hex()
                            )
                        )
                        processMessage(session, message)
                    }
                }
            } catch (e: Exception) {
                if (!shutdown && isCurrentSession(session)) {
                    Log.w(TAG, "Reader stopped", e)
                    cleanupConnection(session, lostConnectionMessage(e))
                }
            }
        }
        thread.isDaemon = true
        thread.name = "BudsRfcommReader"
        thread.start()
    }

    private fun isCurrentSession(session: Int): Boolean =
        synchronized(stateLock) { !shutdown && sessionId == session }

    private fun processMessage(session: Int, message: XiaomiProtocol.Message) {
        when (message.opcode) {
            XiaomiProtocol.OPCODE_AUTH_CHALLENGE,
            XiaomiProtocol.OPCODE_AUTH_CONFIRM -> {
                handleAuthentication(session, message)
                return
            }
            XiaomiProtocol.OPCODE_GET_DEVICE_INFO -> {
                val result = XiaomiProtocol.parseDeviceInfo(message.payload)
                synchronized(stateLock) {
                    if (sessionId != session) return
                    _deviceInfo.value = result.info
                    result.battery?.let {
                        _batteryInfo.value = XiaomiProtocol.mergeBattery(_batteryInfo.value, it)
                    }
                }
            }
            XiaomiProtocol.OPCODE_GET_DEVICE_RUN_INFO -> {
                val result = XiaomiProtocol.parseRunInfo(message.payload, _batteryInfo.value)
                synchronized(stateLock) {
                    if (sessionId != session) return
                    result.battery?.let { _batteryInfo.value = it }
                    result.ancMode?.let {
                        _ancMode.value = it
                        ancUpdateVersion++
                    }
                    result.wearing?.let { _wearing.value = it }
                }
            }
            XiaomiProtocol.OPCODE_GET_CONFIG -> {
                val update = XiaomiProtocol.parseConfig(message.payload, _config.value)
                if (update != null) {
                    synchronized(stateLock) {
                        if (sessionId != session) return
                        _config.value = update.config
                    }
                }
            }
            XiaomiProtocol.OPCODE_REPORT_STATUS -> {
                val result = XiaomiProtocol.parseDeviceUpdate(message.payload, _batteryInfo.value)
                synchronized(stateLock) {
                    if (sessionId != session) return
                    result.battery?.let { _batteryInfo.value = it }
                    result.ancMode?.let {
                        _ancMode.value = it
                        ancUpdateVersion++
                    }
                }
                sendBytes(XiaomiProtocol.encode(XiaomiProtocol.encodeStatusAck(message.sequence)))
            }
            XiaomiProtocol.OPCODE_NOTIFY_CONFIG -> {
                val result = XiaomiProtocol.parseNotifyConfig(message.payload)
                synchronized(stateLock) {
                    if (sessionId != session) return
                    result.ancMode?.let {
                        _ancMode.value = it
                        ancUpdateVersion++
                    }
                    result.inCaseStatus?.let { status ->
                        _config.value = _config.value.copy(inCaseStatus = status)
                    }
                }
                sendBytes(XiaomiProtocol.encode(XiaomiProtocol.encodeNotifyConfigAck(message.sequence)))
            }
        }

        if (message.type == XiaomiProtocol.TYPE_RESPONSE) {
            val waiter = synchronized(stateLock) { pendingResponses.remove(message.sequence) }
            waiter?.complete(message)
        }
    }

    private fun handleAuthentication(session: Int, message: XiaomiProtocol.Message) {
        if (message.opcode == XiaomiProtocol.OPCODE_AUTH_CHALLENGE) {
            if (message.type == XiaomiProtocol.TYPE_RESPONSE) {
                // Earbuds answered our challenge: send AUTH_CONFIRM once.
                var frameToSend: ByteArray? = null
                synchronized(stateLock) {
                    if (sessionId != session || authenticated) return
                    authPending = false
                    if (!authConfirmSent) {
                        val seq = nextSequenceLocked()
                        val bytes = XiaomiProtocol.encode(XiaomiProtocol.encodeAuthConfirm(seq))
                        authConfirmSent = true
                        authConfirmPending = true
                        authConfirmFrame = bytes
                        authNextConfirmRetryMs = nowMs() + AUTH_CONFIRM_RETRY_MS
                        frameToSend = bytes
                    }
                }
                frameToSend?.let { sendBytes(it) }
            } else if (message.payload.size >= 17) {
                // Earbuds challenged us: answer with SAFER+(SEQ, keySchedule(challenge)).
                val challenge = message.payload.copyOfRange(1, 17)
                val response = XiaomiProtocol.encode(
                    XiaomiProtocol.encodeChallengeResponse(message.sequence, challenge)
                )
                synchronized(stateLock) {
                    if (sessionId != session) return
                    authPending = false
                    authConfirmPending = false
                    answeredPeerChallenge = true
                }
                sendBytes(response)
            }
        } else {
            // AUTH_CONFIRM
            if (message.type == XiaomiProtocol.TYPE_RESPONSE) {
                synchronized(stateLock) {
                    if (sessionId != session) return
                    authPending = false
                    authConfirmPending = false
                    if (answeredPeerChallenge) authenticated = true
                }
            } else {
                val status = if (message.payload.size >= 2) {
                    message.payload[1].toInt() and 0xFF
                } else {
                    0
                }
                sendBytes(XiaomiProtocol.encode(XiaomiProtocol.encodeAuthConfirmResponse(message.sequence)))
                synchronized(stateLock) {
                    if (sessionId != session) return
                    authPending = false
                    authConfirmPending = false
                    if (status != 0) {
                        authFailureReason = "Earbuds rejected authentication (status=0x%02X)".format(status)
                    } else {
                        authenticated = true
                    }
                }
            }
        }
    }

    private fun nextSequenceLocked(): Int {
        val sequence = sequenceNumber
        sequenceNumber = (sequenceNumber + 1) and 0xFF
        return sequence
    }

    private suspend fun requestAndAwait(
        build: (Int) -> XiaomiProtocol.Message,
        timeoutMs: Long
    ): XiaomiProtocol.Message? {
        val deferred = CompletableDeferred<XiaomiProtocol.Message?>()
        val message: XiaomiProtocol.Message
        synchronized(stateLock) {
            if (!authenticated || shutdown) return null
            val sequence = nextSequenceLocked()
            message = build(sequence)
            pendingResponses[sequence] = deferred
        }
        if (!sendMessage(message)) {
            synchronized(stateLock) { pendingResponses.remove(message.sequence) }
            return null
        }
        return try {
            withTimeoutOrNull(timeoutMs) { deferred.await() }
        } finally {
            synchronized(stateLock) { pendingResponses.remove(message.sequence) }
        }
    }

    private fun sendMessage(message: XiaomiProtocol.Message): Boolean =
        sendBytes(XiaomiProtocol.encode(message))

    private fun sendBytes(bytes: ByteArray): Boolean {
        var error: IOException? = null
        val ok = synchronized(writeLock) {
            val out = outputStream
            if (out == null) return@synchronized false
            try {
                out.write(bytes)
                out.flush()
                Log.d(TAG, "TX ${bytes.size} bytes: ${bytes.hex()}")
                true
            } catch (e: IOException) {
                error = e
                false
            }
        }
        if (!ok && error != null) {
            val session = synchronized(stateLock) { sessionId }
            cleanupConnection(session, lostConnectionMessage(error!!))
        }
        return ok
    }

    /** Re-queries battery and ANC state over the existing connection. */
    suspend fun refresh(): Boolean = withContext(Dispatchers.IO) {
        cancelScheduledRelease()
        val connected = synchronized(stateLock) { authenticated }
        if (!connected) return@withContext false
        val info = requestAndAwait({ XiaomiProtocol.encodeGetDeviceInfo(it) }, QUERY_TIMEOUT_MS)
        val runInfo = requestAndAwait({ XiaomiProtocol.encodeGetDeviceRunInfo(it) }, QUERY_TIMEOUT_MS)
        val configsUpdated = fetchConfigs()
        info != null || runInfo != null || configsUpdated
    }

    /**
     * Switches the earbuds noise-control mode and verifies the result by
     * reading the current mode back from the earbuds.
     */
    suspend fun switchAncMode(mode: AncMode): Boolean = withContext(Dispatchers.IO) {
        cancelScheduledRelease()
        val command: XiaomiProtocol.Message
        val startVersion: Long
        synchronized(stateLock) {
            if (!authenticated) {
                _lastError.value = "Not connected"
                return@withContext false
            }
            startVersion = ancUpdateVersion
            command = XiaomiProtocol.encodeSetAncMode(nextSequenceLocked(), mode)
        }
        Log.d(TAG, "Setting ANC mode to $mode")

        if (!sendMessage(command)) {
            _lastError.value = "Failed to send ANC command"
            return@withContext false
        }

        var verified = false
        for (attempt in 0 until COMMAND_VERIFY_ATTEMPTS) {
            val response = requestAndAwait(
                { XiaomiProtocol.encodeGetDeviceRunInfo(it) },
                VERIFY_TIMEOUT_MS
            )
            val reported = response?.let {
                XiaomiProtocol.parseRunInfo(it.payload, _batteryInfo.value).ancMode
            }
            val notifiedCurrent = synchronized(stateLock) {
                ancUpdateVersion > startVersion && _ancMode.value == mode
            }
            if (reported == mode || notifiedCurrent) {
                verified = true
                break
            }
            if (attempt < COMMAND_VERIFY_ATTEMPTS - 1) delay(150)
        }

        if (verified) {
            _lastError.value = null
            Log.d(TAG, "ANC mode confirmed as $mode")
            true
        } else {
            _lastError.value = "Earbuds did not confirm ${mode.label} mode"
            false
        }
    }

    /** Switches the earbuds ANC mode without suspending. */
    fun switchAncModeAsync(mode: AncMode) {
        scope.launch { switchAncMode(mode) }
    }

    /** Requests all config values supported by the detected device profile. */
    private suspend fun fetchConfigs(): Boolean = coroutineScope {
        val ids = supportedConfigIds()
        if (ids.isEmpty()) return@coroutineScope false
        ids.map { id ->
            async {
                requestAndAwait(
                    { XiaomiProtocol.encodeGetConfig(it, id) },
                    CONFIG_QUERY_TIMEOUT_MS
                ) != null
            }
        }.map { it.await() }.any { it }
    }

    private fun supportedConfigIds(): List<Int> {
        val features = profile.features
        return buildList {
            // In-case bitmap and serial are answered across the family
            // (unsupported ids answer a single 00, which parses to nothing).
            add(XiaomiProtocol.CONFIG_IN_CASE)
            add(XiaomiProtocol.CONFIG_SERIAL_NUMBER)
            if (features.gestures) {
                add(XiaomiProtocol.CONFIG_GESTURES)
                add(XiaomiProtocol.CONFIG_LONG_PRESS_CYCLE)
            }
            if (features.lowLatency) add(XiaomiProtocol.CONFIG_LOW_LATENCY)
            if (features.customEq) add(XiaomiProtocol.CONFIG_CUSTOM_EQ)
            if (features.equalizer) add(XiaomiProtocol.CONFIG_EQ_PRESET)
            if (features.dualConnection) add(XiaomiProtocol.CONFIG_DOUBLE_CONNECTION)
            if (features.autoAnswer) add(XiaomiProtocol.CONFIG_AUTO_ANSWER)
            if (features.earDetection) add(XiaomiProtocol.CONFIG_EAR_DETECTION)
            if (features.anc || features.transparency) add(XiaomiProtocol.CONFIG_SOUND_CONTROL)
            if (features.adaptiveSound) add(XiaomiProtocol.CONFIG_ADAPTIVE_SOUND)
            if (features.adaptiveAnc) {
                add(XiaomiProtocol.CONFIG_ADAPTIVE_ANC)
                add(XiaomiProtocol.CONFIG_CUSTOMIZED_ANC)
            }
        }
    }

    private suspend fun applyConfig(configId: Int, values: ByteArray): Boolean =
        withContext(Dispatchers.IO) {
            cancelScheduledRelease()
            val command: XiaomiProtocol.Message
            synchronized(stateLock) {
                if (!authenticated || shutdown) {
                    _lastError.value = "Not connected"
                    return@withContext false
                }
                command = XiaomiProtocol.encodeSetConfig(nextSequenceLocked(), configId, values)
            }
            if (!sendMessage(command)) {
                _lastError.value = "Failed to update earbuds settings"
                return@withContext false
            }
            val response = requestAndAwait(
                { XiaomiProtocol.encodeGetConfig(it, configId) },
                CONFIG_QUERY_TIMEOUT_MS
            )
            if (response == null) {
                _lastError.value = "Earbuds did not confirm the setting"
                false
            } else {
                _lastError.value = null
                true
            }
        }

    suspend fun setEqPreset(preset: Int): Boolean = applyConfig(
        XiaomiProtocol.CONFIG_EQ_PRESET,
        byteArrayOf(preset.toByte())
    )

    suspend fun setGesture(type: GestureType, leftSide: Boolean, action: Int): Boolean {
        val left = if (leftSide) action else 0xFF
        val right = if (leftSide) 0xFF else action
        return applyConfig(
            XiaomiProtocol.CONFIG_GESTURES,
            byteArrayOf(type.protocolType.toByte(), left.toByte(), right.toByte())
        )
    }

    suspend fun setDoubleConnection(enabled: Boolean): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_DOUBLE_CONNECTION, byteArrayOf(if (enabled) 1 else 0))

    suspend fun setAutoAnswer(enabled: Boolean): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_AUTO_ANSWER, byteArrayOf(if (enabled) 1 else 0))

    suspend fun setAdaptiveSound(enabled: Boolean): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_ADAPTIVE_SOUND, byteArrayOf(if (enabled) 1 else 0))

    suspend fun setAdaptiveAnc(enabled: Boolean): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_ADAPTIVE_ANC, byteArrayOf(if (enabled) 1 else 0))

    suspend fun setCustomizedAnc(enabled: Boolean): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_CUSTOMIZED_ANC, byteArrayOf(if (enabled) 1 else 0))

    suspend fun setEffectStrength(target: Int, strength: Int): Boolean =
        applyConfig(
            XiaomiProtocol.CONFIG_SOUND_CONTROL,
            byteArrayOf(target.toByte(), strength.toByte())
        )

    suspend fun setLowLatency(enabled: Boolean): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_LOW_LATENCY, byteArrayOf(if (enabled) 1 else 0))

    /**
     * Sets which noise modes the long-press cycles per side (config 0x0A
     * bitmasks). A null mask leaves that side untouched (`0xFF` on the wire).
     */
    suspend fun setLongPressCycle(leftMask: Int?, rightMask: Int?): Boolean =
        applyConfig(
            XiaomiProtocol.CONFIG_LONG_PRESS_CYCLE,
            byteArrayOf(
                (leftMask ?: 0xFF).toByte(),
                (rightMask ?: 0xFF).toByte()
            )
        )

    /** Rings (or stops ringing) one/both earbuds for "find my earbuds". */
    suspend fun findEarbuds(ringing: Boolean, side: Int): Boolean =
        applyConfig(
            XiaomiProtocol.CONFIG_FIND_EARBUDS,
            XiaomiProtocol.findEarbudsValues(ringing, side)
        )

    /** Writes a custom EQ curve (config 0x37). Frequencies come from the earbuds' report. */
    suspend fun setCustomEq(bands: List<EqBand>): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_CUSTOM_EQ, XiaomiProtocol.encodeCustomEqValues(bands))

    /** Resets the custom EQ curve to flat (config 0x37). */
    suspend fun resetCustomEq(): Boolean =
        applyConfig(XiaomiProtocol.CONFIG_CUSTOM_EQ, XiaomiProtocol.encodeResetCustomEqValues())

    suspend fun setEarDetection(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        cancelScheduledRelease()
        val command: XiaomiProtocol.Message
        synchronized(stateLock) {
            if (!authenticated || shutdown) {
                _lastError.value = "Not connected"
                return@withContext false
            }
            command = XiaomiProtocol.encodeSetEarDetection(nextSequenceLocked(), enabled)
        }
        if (!sendMessage(command)) {
            _lastError.value = "Failed to update ear detection"
            return@withContext false
        }
        synchronized(stateLock) {
            _config.value = _config.value.copy(earDetection = enabled)
        }
        _lastError.value = null
        true
    }

    /** Disconnects and clears cached device state (explicit Disconnect button). */
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        cancelScheduledRelease()
        cleanupConnection(clearState = true, clearError = true)
    }

    /**
     * Releases the RFCOMM socket without clearing cached battery/ANC state.
     * Useful so the Xiaomi Earbuds companion app can acquire the control
     * socket when our app is backgrounded or the widget is idle.
     */
    fun releaseConnection() {
        cancelScheduledRelease()
        cleanupConnection()
    }

    /**
     * Releases the control socket after [delayMs] unless another command
     * cancels the schedule. Runs [onReleased] after the socket is freed so UI
     * can refresh its "tap to connect" state.
     */
    fun scheduleRelease(delayMs: Long, onReleased: () -> Unit = {}) {
        releaseJob?.cancel()
        releaseJob = scope.launch {
            delay(delayMs)
            val wasAuthenticated = synchronized(stateLock) { authenticated }
            if (wasAuthenticated) {
                cleanupConnection()
                onReleased()
            }
        }
    }

    private fun cancelScheduledRelease() {
        releaseJob?.cancel()
        releaseJob = null
    }

    /** Closes the connection without suspending and shuts down this manager. */
    fun close() {
        shutdown = true
        cancelScheduledRelease()
        scope.cancel()
        cleanupConnection(clearState = true, clearError = true)
    }

    private fun cleanupConnection(
        expectedSession: Int? = null,
        error: String? = null,
        clearState: Boolean = false,
        clearError: Boolean = false
    ) {
        val socketToClose: BluetoothSocket?
        val inputToClose: InputStream?
        val outputToClose: OutputStream?
        val pendingToCancel: List<CompletableDeferred<XiaomiProtocol.Message?>>
        synchronized(stateLock) {
            if (expectedSession != null && sessionId != expectedSession) return
            sessionId++
            authenticated = false
            authPending = false
            authConfirmPending = false
            authStartFrame = null
            authConfirmFrame = null
            authConfirmSent = false
            answeredPeerChallenge = false
            authFailureReason = null
            socketToClose = socket
            inputToClose = inputStream
            outputToClose = outputStream
            socket = null
            inputStream = null
            outputStream = null
            pendingToCancel = pendingResponses.values.toList()
            pendingResponses.clear()
            if (clearState) {
                _batteryInfo.value = BatteryInfo()
                _ancMode.value = AncMode.OFF
                _deviceInfo.value = XiaomiProtocol.DeviceInfo()
                _config.value = BudsConfig()
                _wearing.value = null
            }
            _connectionState.value = ConnectionState.DISCONNECTED
            if (error != null) _lastError.value = error
            if (clearError) _lastError.value = null
        }
        pendingToCancel.forEach { it.complete(null) }
        closeQuietly(inputToClose)
        closeQuietly(outputToClose)
        closeQuietly(socketToClose)
        if (socketToClose != null) {
            Log.d(TAG, "Control socket released")
        }
    }

    private fun closeQuietly(closeable: java.io.Closeable?) {
        try {
            closeable?.close()
        } catch (_: Exception) {
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is SecurityException -> "Bluetooth permission denied"
        is IOException -> {
            val message = e.message?.lowercase().orEmpty()
            if (message.contains("refused") || message.contains("busy") ||
                message.contains("socket") || message.contains("closed") ||
                message.contains("read failed") || message.contains("timeout") ||
                message.contains("cancelled") || message.contains("connection")
            ) {
                "Could not reach the earbuds' control channel. Make sure the buds are " +
                    "out of the case/powered on and nearby, close the Xiaomi Earbuds app " +
                    "(the control socket allows only one app at a time), make sure the " +
                    "buds aren't connected to another phone, then try again."
            } else {
                "Bluetooth connection failed: ${e.message ?: "unknown error"}"
            }
        }
        else -> e.message ?: "Unknown Bluetooth error"
    }

    private fun lostConnectionMessage(e: Exception): String = when (e) {
        is SecurityException -> "Bluetooth permission denied"
        else -> "Connection to earbuds was lost. Close the Xiaomi Earbuds app if it " +
            "is using the control channel, then try again."
    }

    private fun nowMs(): Long = System.currentTimeMillis()

    private fun ByteArray.hex(): String = joinToString("") { "%02X".format(it) }

    companion object {
        private const val TAG = "BudsBluetoothManager"
        private const val AUTH_TOTAL_TIMEOUT_MS = 25_000L
        private const val AUTH_CHALLENGE_RETRY_MS = 2_000L
        private const val AUTH_CONFIRM_RETRY_MS = 5_000L
        private const val INITIAL_QUERY_TIMEOUT_MS = 2_000L
        private const val QUERY_TIMEOUT_MS = 2_000L
        private const val VERIFY_TIMEOUT_MS = 1_500L
        private const val CONFIG_QUERY_TIMEOUT_MS = 1_200L
        private const val COMMAND_VERIFY_ATTEMPTS = 3

        @Volatile
        private var instance: BudsBluetoothManager? = null

        /** Returns the current manager, or null if none has been created. */
        fun getInstance(): BudsBluetoothManager? = instance

        /**
         * Returns the existing manager when it is already bound to [address],
         * otherwise creates and stores a new manager for that device.
         */
        fun getOrCreate(context: Context, address: String): BudsBluetoothManager? {
            val existing = instance
            if (existing != null && existing.device.address == address && !existing.isShutdown) {
                return existing
            }

            val adapter = bluetoothAdapter(context) ?: return null
            if (!adapter.isEnabled) return null

            return try {
                val device = adapter.getRemoteDevice(address)
                synchronized(this) {
                    val current = instance
                    if (current != null && current.device.address == address && !current.isShutdown) {
                        current
                    } else {
                        current?.close()
                        BudsBluetoothManager(context, device).also { instance = it }
                    }
                }
            } catch (e: SecurityException) {
                Log.e(TAG, "Missing Bluetooth permission", e)
                null
            } catch (e: IllegalArgumentException) {
                Log.e(TAG, "Invalid Bluetooth address: $address", e)
                null
            }
        }

        /** Returns paired devices, optionally filtered by name. */
        fun bondedDevices(context: Context, nameFilter: String? = null): List<BluetoothDevice> {
            val adapter = bluetoothAdapter(context) ?: return emptyList()
            return try {
                adapter.bondedDevices.orEmpty()
                    .filter { device ->
                        nameFilter == null ||
                            device.name?.contains(nameFilter, ignoreCase = true) == true
                    }
                    .sortedBy { it.name ?: it.address }
            } catch (e: SecurityException) {
                Log.e(TAG, "Missing Bluetooth permission while reading bonded devices", e)
                emptyList()
            }
        }

        private fun bluetoothAdapter(context: Context): BluetoothAdapter? {
            val manager = context.applicationContext
                .getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            return manager?.adapter
        }
    }
}
