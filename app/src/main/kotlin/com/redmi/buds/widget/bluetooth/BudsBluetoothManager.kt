package com.redmi.buds.widget.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.util.Log
import com.redmi.buds.widget.device.AncMode
import com.redmi.buds.widget.device.BatteryInfo
import com.redmi.buds.widget.protocol.XiaomiProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.UUID

/**
 * Owns the RFCOMM connection to a pair of Xiaomi/Redmi earbuds and exposes
 * connection, battery and ANC state as [StateFlow]s.
 *
 * All socket I/O is serialized through a single lock and performed on the IO
 * dispatcher so callers (Activities and Widget receivers) never block the main
 * thread.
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
    private val ioLock = Any()
    private val random = SecureRandom()
    private val serviceUuid = UUID.fromString(XiaomiProtocol.SERVICE_UUID)

    private var socket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    private var currentSequence = 0
    private var authenticated = false
    private var closed = false

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryInfo = MutableStateFlow(BatteryInfo())
    val batteryInfo: StateFlow<BatteryInfo> = _batteryInfo.asStateFlow()

    private val _ancMode = MutableStateFlow(AncMode.OFF)
    val ancMode: StateFlow<AncMode> = _ancMode.asStateFlow()

    private val _deviceInfo = MutableStateFlow(XiaomiProtocol.DeviceInfo())
    val deviceInfo: StateFlow<XiaomiProtocol.DeviceInfo> = _deviceInfo.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    val displayName: String
        get() = try {
            device.name?.takeIf { it.isNotBlank() } ?: "REDMI Buds"
        } catch (e: SecurityException) {
            "REDMI Buds"
        }

    val isConnected: Boolean
        get() = _connectionState.value == ConnectionState.CONNECTED

    /** Starts a connection without suspending. */
    fun connectAsync() {
        scope.launch { connect() }
    }

    /** Connects, authenticates and performs the initial device queries. */
    suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        if (closed) return@withContext false
        synchronized(ioLock) { connectLocked() }
    }

    private fun connectLocked(): Boolean {
        if (authenticated && _connectionState.value == ConnectionState.CONNECTED) return true
        if (_connectionState.value != ConnectionState.DISCONNECTED) cleanupLocked()

        _connectionState.value = ConnectionState.CONNECTING
        _lastError.value = null
        Log.d(TAG, "Connecting to ${device.address}")

        return try {
            val newSocket = device.createRfcommSocketToServiceRecord(serviceUuid)
            socket = newSocket
            newSocket.connect()
            inputStream = newSocket.inputStream
            outputStream = newSocket.outputStream

            _connectionState.value = ConnectionState.AUTHENTICATING
            if (!authenticateLocked()) {
                throw IOException("Authentication handshake failed")
            }

            queryTargetInfoLocked()
            queryRunInfoLocked()

            _connectionState.value = ConnectionState.CONNECTED
            _lastError.value = null
            Log.d(TAG, "Connected and authenticated to ${device.address}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed", e)
            _lastError.value = friendlyError(e)
            cleanupLocked()
            false
        }
    }

    private fun authenticateLocked(): Boolean {
        for (attempt in 1..MAX_AUTH_RETRIES) {
            try {
                val challenge = ByteArray(AUTH_CHALLENGE_SIZE).also(random::nextBytes)
                val payload = XiaomiProtocol.authPayload(nextSequence(), challenge)
                val frame = XiaomiProtocol.encodeFrame(
                    flags = XiaomiProtocol.FLAG_COMMAND or XiaomiProtocol.FLAG_WANTS_ANSWER,
                    opcode = XiaomiProtocol.OPCODE_AUTH,
                    payload = payload
                )
                writeFrameLocked(frame)
                val response = readFrameLocked(AUTH_TIMEOUT_MS)
                val status = response?.let { XiaomiProtocol.responseStatus(it.payload) }
                if (status == 0) {
                    authenticated = true
                    Log.d(TAG, "Authentication succeeded on attempt $attempt")
                    return true
                }
                Log.w(TAG, "Authentication attempt $attempt failed (status=$status)")
            } catch (e: Exception) {
                Log.w(TAG, "Authentication attempt $attempt error: ${e.message}")
            }
            if (attempt < MAX_AUTH_RETRIES) sleepQuietly(500)
        }
        return false
    }

    private fun queryTargetInfoLocked() {
        try {
            val response = exchangeLocked(
                flags = XiaomiProtocol.FLAG_COMMAND or XiaomiProtocol.FLAG_WANTS_ANSWER,
                opcode = XiaomiProtocol.OPCODE_GET_TARGET_INFO,
                payload = XiaomiProtocol.requestPayload(nextSequence()),
                timeoutMs = QUERY_TIMEOUT_MS
            )
            if (response != null && XiaomiProtocol.responseStatus(response.payload) == 0) {
                val data = XiaomiProtocol.responseData(response.payload)
                _deviceInfo.value = XiaomiProtocol.parseTargetInfo(data)
            } else {
                Log.w(TAG, "No valid GET_TARGET_INFO response")
            }
        } catch (e: Exception) {
            Log.w(TAG, "GET_TARGET_INFO failed: ${e.message}")
        }
    }

    private fun queryRunInfoLocked() {
        try {
            val response = exchangeLocked(
                flags = XiaomiProtocol.FLAG_COMMAND or XiaomiProtocol.FLAG_WANTS_ANSWER,
                opcode = XiaomiProtocol.OPCODE_GET_DEVICE_RUN_INFO,
                payload = XiaomiProtocol.requestPayload(nextSequence()),
                timeoutMs = QUERY_TIMEOUT_MS
            )
            if (response != null && XiaomiProtocol.responseStatus(response.payload) == 0) {
                val data = XiaomiProtocol.responseData(response.payload)
                val info = XiaomiProtocol.parseRunInfo(data, _batteryInfo.value)
                info.battery?.let { _batteryInfo.value = it }
                info.ancMode?.let { _ancMode.value = it }
            } else {
                Log.w(TAG, "No valid GET_DEVICE_RUN_INFO response")
            }
        } catch (e: Exception) {
            Log.w(TAG, "GET_DEVICE_RUN_INFO failed: ${e.message}")
        }
    }

    /** Re-queries battery and ANC state over the existing connection. */
    suspend fun refresh(): Boolean = withContext(Dispatchers.IO) {
        synchronized(ioLock) {
            if (!authenticated) return@synchronized false
            queryRunInfoLocked()
            true
        }
    }

    /** Switches the earbuds ANC mode. */
    suspend fun switchAncMode(mode: AncMode): Boolean = withContext(Dispatchers.IO) {
        synchronized(ioLock) { switchAncModeLocked(mode) }
    }

    /** Switches the earbuds ANC mode without suspending. */
    fun switchAncModeAsync(mode: AncMode) {
        scope.launch { switchAncMode(mode) }
    }

    private fun switchAncModeLocked(mode: AncMode): Boolean {
        if (!authenticated || outputStream == null) {
            _lastError.value = "Not connected"
            return false
        }
        return try {
            val response = exchangeLocked(
                flags = XiaomiProtocol.FLAG_COMMAND or XiaomiProtocol.FLAG_WANTS_ANSWER,
                opcode = XiaomiProtocol.OPCODE_SET_TARGET_INFO,
                payload = XiaomiProtocol.setAncPayload(nextSequence(), mode),
                timeoutMs = COMMAND_TIMEOUT_MS
            )
            if (response != null && XiaomiProtocol.responseStatus(response.payload) == 0) {
                _ancMode.value = mode
                _lastError.value = null
                Log.d(TAG, "ANC mode switched to $mode")
                true
            } else {
                _lastError.value = "Earbuds rejected ANC mode change"
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error switching ANC mode", e)
            _lastError.value = friendlyError(e)
            cleanupLocked()
            false
        }
    }

    private fun exchangeLocked(
        flags: Int,
        opcode: Int,
        payload: ByteArray,
        timeoutMs: Int
    ): XiaomiProtocol.Frame? {
        writeFrameLocked(XiaomiProtocol.encodeFrame(flags, opcode, payload))
        return readFrameLocked(timeoutMs)
    }

    private fun writeFrameLocked(frame: ByteArray) {
        val out = outputStream ?: throw IOException("Output stream not available")
        out.write(frame)
        out.flush()
    }

    private fun readFrameLocked(timeoutMs: Int): XiaomiProtocol.Frame? {
        val header = readExactLocked(XiaomiProtocol.HEADER_SIZE, timeoutMs) ?: return null
        val totalLength = XiaomiProtocol.frameLength(header) ?: throw IOException("Invalid frame header")
        val remainder = readExactLocked(totalLength - XiaomiProtocol.HEADER_SIZE, timeoutMs) ?: return null
        val frameBytes = header + remainder
        return XiaomiProtocol.decodeFrame(frameBytes) ?: throw IOException("Invalid frame body")
    }

    private fun readExactLocked(count: Int, timeoutMs: Int): ByteArray? {
        if (count <= 0) return ByteArray(0)
        val stream = inputStream ?: throw IOException("Input stream not available")
        val buffer = ByteArray(count)
        var offset = 0
        val deadline = System.nanoTime() + timeoutMs * 1_000_000L

        while (offset < count) {
            val available = stream.available()
            if (available > 0) {
                val toRead = minOf(available, count - offset)
                val read = stream.read(buffer, offset, toRead)
                if (read < 0) throw IOException("Stream closed")
                offset += read
            } else {
                if (System.nanoTime() > deadline) return null
                sleepQuietly(5)
            }
        }
        return buffer
    }

    private fun nextSequence(): Int {
        val sequence = currentSequence
        currentSequence = (currentSequence + 1) and 0xFF
        return sequence
    }

    /** Closes the connection without suspending. */
    fun close() {
        closed = true
        scope.cancel()
        synchronized(ioLock) { cleanupLocked() }
    }

    private fun cleanupLocked() {
        authenticated = false
        try {
            inputStream?.close()
        } catch (_: Exception) {
        }
        try {
            outputStream?.close()
        } catch (_: Exception) {
        }
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        inputStream = null
        outputStream = null
        socket = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    /** Clears cached device state and disconnects. */
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        synchronized(ioLock) {
            cleanupLocked()
            _batteryInfo.value = BatteryInfo()
            _ancMode.value = AncMode.OFF
            _deviceInfo.value = XiaomiProtocol.DeviceInfo()
            _lastError.value = null
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is SecurityException -> "Bluetooth permission denied"
        is IOException -> e.message ?: "Bluetooth connection failed"
        else -> e.message ?: "Unknown Bluetooth error"
    }

    private fun sleepQuietly(millis: Long) {
        try {
            Thread.sleep(millis)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    companion object {
        private const val TAG = "BudsBluetoothManager"
        private const val MAX_AUTH_RETRIES = 3
        private const val AUTH_CHALLENGE_SIZE = 16
        private const val AUTH_TIMEOUT_MS = 5000
        private const val QUERY_TIMEOUT_MS = 5000
        private const val COMMAND_TIMEOUT_MS = 3000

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
            if (existing != null && existing.device.address == address && !existing.closed) {
                return existing
            }

            val adapter = bluetoothAdapter(context) ?: return null
            if (!adapter.isEnabled) return null

            return try {
                val device = adapter.getRemoteDevice(address)
                synchronized(this) {
                    val current = instance
                    if (current != null && current.device.address == address && !current.closed) {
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
                .getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            return manager?.adapter
        }
    }
}
