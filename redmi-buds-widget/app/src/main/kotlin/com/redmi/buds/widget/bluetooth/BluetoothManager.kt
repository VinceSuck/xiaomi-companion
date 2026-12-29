package com.redmi.buds.widget.bluetooth

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import com.redmi.buds.widget.device.BatteryInfo
import com.redmi.buds.widget.device.AncMode
import java.util.*
import java.util.concurrent.*

class BluetoothManager private constructor(
    private val device: BluetoothDevice
) {

    companion object {
        @Volatile
        private var INSTANCE: BluetoothManager? = null

        fun getInstance(): BluetoothManager? {
            return INSTANCE
        }

        fun initialize(device: BluetoothDevice): BluetoothManager {
            val manager = BluetoothManager(device)
            INSTANCE = manager
            return manager
        }
    }

    private val TAG = "BluetoothManager"

    // RFCOMM UUID for Xiaomi earbuds
    private val SERVICE_UUID = UUID.fromString("0000FD2D-0000-1000-8000-00805F9B34FB")

    // Authentication constants
    private val AUTH_OPCODE = 0x11
    private val MAX_RETRIES = 3

    // States
    enum class BluetoothConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        AUTHENTICATING
    }

    // Battery info from earbuds
    data class BatteryData(
        val left: Int = 0,
        val right: Int = 0,
        val case: Int = 0,
        val caseCharging: Boolean = false
    )

    // Current ANC mode
    enum class AncMode {
        OFF,
        ANC,
        TRANSPARENCY
    }

    // Battery info observable flow
    private val batteryInfoSubject = MutableStateFlow(BatteryData())
    val batteryInfoFlow = batteryInfoSubject.asFlow()

    private val ancModeSubject = MutableStateFlow(AncMode.OFF)
    val ancModeFlow = ancModeSubject.asFlow()

    private val connectionStateSubject = MutableStateFlow(BluetoothConnectionState.DISCONNECTED)
    val connectionStateFlow = connectionStateSubject.asFlow()

    // Bluetooth socket and streams
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: java.io.OutputStream? = null
    private var inputStream: java.io.InputStream? = null

    private var currentSequence = 0
    private var isAuthenticated = false

    private val connectionLock = Any()
    private val writeLock = Any()

    private initBlock {
        // Ensure single instance
        if (INSTANCE != null) {
            throw IllegalStateException("BluetoothManager already initialized. Use getInstance().initialize(device)")
        }
    }

    companion object {
        @Volatile
        private var singleInstance: BluetoothManager? = null

        fun getInstance(): BluetoothManager? = singleInstance

        fun initialize(device: BluetoothDevice): BluetoothManager {
            require(device.name != null && device.name.contains("Redmi")) { "Device must be REDMI Buds" }
            singleInstance = BluetoothManager(device)
            return singleInstance!!
        }
    }

    private fun BluetoothManager(device: BluetoothDevice) {
        this.device = device
    }

    fun startConnection() {
        synchronized(connectionLock) {
            if (connectionStateSubject.value != BluetoothConnectionState.DISCONNECTED) {
                return
            }

            connectionStateSubject.value = BluetoothConnectionState.CONNECTING
            Log.d(TAG, "Starting Bluetooth connection")

            // Connect via RFCOMM
            launch {
                try {
                    bluetoothSocket = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                    bluetoothSocket?.connect()

                    outputStream = bluetoothSocket!!.outputStream
                    inputStream = bluetoothSocket!!.inputStream

                    // Perform authentication
                    if (!authenticate()) {
                        connectionStateSubject.value = BluetoothConnectionState.DISCONNECTED
                        bluetoothSocket?.close()
                        bluetoothSocket = null
                        outputStream = null
                        inputStream = null
                        return
                    }

                    // After successful auth, query device info
                    queryDeviceInfo()

                    connectionStateSubject.value = BluetoothConnectionState.CONNECTED
                    Log.d(TAG, "Connected and authenticated successfully")

                } catch (e: Exception) {
                    Log.e(TAG, "Connection failed", e)
                    connectionStateSubject.value = BluetoothConnectionState.DISCONNECTED
                    try {
                        bluetoothSocket?.close()
                    } catch (e2: Exception) {
                        // Ignore
                    }
                    bluetoothSocket = null
                    outputStream = null
                    inputStream = null
                }
            }
        }
    }

    private fun authenticate(): Boolean {
        Log.d(TAG, "Starting authentication handshake")

        launch {
            var attempts = 0
            while (attempts < MAX_RETRIES && !isAuthenticated) {
                attempts++
                try {
                    // Send authentication challenge
                    val challenge = generateChallenge()
                    val authFrame = buildXiaomiFrame(
                        flags = 0x80 or 0x40,  // command + wants answer
                        opcode = AUTH_OPCODE,
                        payload = buildAuthChallenge(challenge)
                    )

                    outputStream?.write(authFrame)

                    // Wait for authentication response
                    val response = readFrame(timeoutMs = 5000)
                    if (response?.status == 0 && response?.body?.size >= 2) {
                        // Authentication successful
                        isAuthenticated = true
                        Log.d(TAG, "Authentication successful")
                        return true
                    } else {
                        Log.w(TAG, "Authentication failed, response: ${response?.status}")
                        if (attempts < MAX_RETRIES) {
                            Thread.sleep(1000)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Authentication error", e)
                    if (attempts < MAX_RETRIES) {
                        Thread.sleep(1000)
                    }
                }
            }
            false
        }
    }

    private fun generateChallenge(): ByteArray {
        // Generate 16-byte random challenge
        val random = SecureRandom()
        val challenge = ByteArray(16)
        nextBytes(challenge)
        return challenge
    }

    private fun buildAuthChallenge(challenge: ByteArray): ByteArray {
        val payload = ByteArray(1 + challenge.size)
        payload[0] = currentSequence.toByte() and 0xFF
        payload[1..16] = challenge
        return payload
    }

    private fun queryDeviceInfo() {
        launch {
            // GET_TARGET_INFO (0x02) - discover device info
            val frame = buildXiaomiFrame(
                flags = 0x80 or 0x40,
                opcode = 0x02,
                payload = buildSequence()
            )

            outputStream?.write(frame)

            val response = readFrame(timeoutMs = 5000)
            if (response != null) {
                parseTargetInfo(response.body)
            }

            // GET_DEVICE_RUN_INFO (0x09) - get battery and noise state
            val runInfoFrame = buildXiaomiFrame(
                flags = 0x80 or 0x40,
                opcode = 0x09,
                payload = buildSequence()
            )

            outputStream?.write(runInfoFrame)

            val runInfoResponse = readFrame(timeoutMs = 5000)
            if (runInfoResponse != null) {
                parseDeviceRunInfo(runInfoResponse.body)
            }
        }
    }

    private fun buildSequence(): ByteArray {
        val seq = ByteArray(1)
        seq[0] = currentSequence.toByte() and 0xFF
        currentSequence = (currentSequence + 1) and 0xFF
        return seq
    }

    private fun parseTargetInfo(body: ByteArray) {
        // Parse TLV from GET_TARGET_INFO response
        // Format: length(1) | type(1) | value...
        var offset = 0
        while (offset < body.size) {
            val length = body[offset].toInt() and 0xFF
            val type = body[offset + 1].toInt() and 0xFF
            offset += 2

            if (offset + length > body.size) break

            val value = body.subSequence(offset, offset + length).toByteArray()
            offset += length

            // Process based on type
            when (type) {
                0x01 -> { // Vendor ID
                    // Log.d(TAG, "VID: ${hex(value)}")
                }
                0x02 -> { // Product ID
                    // Log.d(TAG, "PID: ${hex(value)}")
                }
                0x03 -> { // Device name (UTF-8)
                    // Name is in value
                }
                0x07 -> { // Battery info starts here
                    parseBatteryInfo(value)
                }
            }
        }
    }

    private fun parseBatteryInfo(body: ByteArray) {
        // TLV format for battery: index(1) | type(1) | left(1) | right(1) | case(1)
        // From Gadgetbridge: index 0x07, 3 bytes: left, right, case
        if (body.size >= 3) {
            val left = body[0].toInt() and 0x7F
            val right = body[1].toInt() and 0x7F
            val caseLevel = body[2].toInt() and 0x7F
            val caseCharging = (body[2] and 0x80) != 0

            batteryInfoSubject.value = batteryInfoSubject.value.copy(
                left = if (left > 0) left else batteryInfoSubject.value.left,
                right = if (right > 0) right else batteryInfoSubject.value.right,
                case = if (caseLevel > 0) caseLevel else batteryInfoSubject.value.case,
                caseCharging = caseCharging || batteryInfoSubject.value.caseCharging
            )
            Log.d(TAG, "Battery - Left: $left%, Right: $right%, Case: $caseLevel% (charging: $caseCharging)")
        }
    }

    private fun parseDeviceRunInfo(body: ByteArray) {
        // Parse device run info TLV
        // From protocol: type 3 = EDR status, 4 = power mode, 5 = vendor data,
        // 6 = TWS role, 9 = noise state, 10 = wear monitor
        var offset = 0
        while (offset < body.size) {
            if (offset + 2 > body.size) break
            val length = body[offset].toInt() and 0xFF
            val type = body[offset + 1].toInt() and 0xFF
            offset += 2

            if (offset + length > body.size) break

            val value = body.subSequence(offset, offset + length).toByteArray()
            offset += length

            when (type) {
                0x09 -> { // Noise state
                    // Parse ANC mode from noise state
                    if (value.size >= 1) {
                        val noiseState = value[0].toInt() and 0xFF
                        updateAncModeFromNoiseState(noiseState)
                    }
                }
                0x04 -> { // Power mode
                    // Could be used for additional state
                }
            }
        }
    }

    private fun updateAncModeFromNoiseState(noiseState: Int) {
        when (noiseState) {
            0 -> ancModeSubject.value = AncMode.OFF
            1 -> ancModeSubject.value = AncMode.ANC
            2 -> ancModeSubject.value = AncMode.TRANSPARENCY
            else -> Unit
        }
    }

    fun switchAncMode(to mode: AncMode) {
        if (!isAuthenticated || outputStream == null) {
            Log.w(TAG, "Cannot switch ANC - not authenticated or connected")
            return
        }

        val modeByte = when (mode) {
            AncMode.OFF -> 0x00
            AncMode.ANC -> 0x01
            AncMode.TRANSPARENCY -> 0x02
            else -> 0x00
        }

        launch {
            val frame = buildXiaomiFrame(
                flags = 0x80,  // command (no wants answer for mode switch)
                opcode = 0x08, // SET_TARGET_INFO
                payload = buildSequence() + 0x04.toByte() + modeByte
            )

            try {
                outputStream?.write(frame)

                // Wait for response
                val response = readFrame(timeoutMs = 3000)
                if (response?.status == 0) {
                    // Update local state
                    when (mode) {
                        AncMode.OFF -> ancModeSubject.value = AncMode.OFF
                        AncMode.ANC -> ancModeSubject.value = AncMode.ANC
                        AncMode.TRANSPARENCY -> ancModeSubject.value = AncMode.TRANSPARENCY
                    }
                    Log.d(TAG, "ANC mode switched to ${mode}")
                } else {
                    Log.w(TAG, "ANC mode switch failed, status: ${response?.status}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error switching ANC mode", e)
            }
        }
    }

    private fun buildXiaomiFrame(flags: Int, opcode: Int, payload: ByteArray): ByteArray {
        val frame = ByteArray(8 + payload.size)
        // Header: FE DC BA
        frame[0] = 0xFE.toByte()
        frame[1] = 0xDC.toByte()
        frame[2] = 0xBA.toByte()
        // Flags
        frame[3] = flags.toByte()
        // Opcode
        frame[4] = opcode.toByte()
        // Payload length (2 bytes, big endian)
        frame[5] = (payload.size shr 8).toByte()
        frame[6] = payload.size.toByte()
        // Payload
        payload.copyInto(frame, 7)
        // Footer: EF
        frame[frame.size - 1] = 0xEF.toByte()
        return frame
    }

    private fun readFrame(timeoutMs: Int): XiaomiFrame? {
        // Simple frame reading with timeout
        // In production, use proper buffered reading
        try {
            val startTime = SystemClock.uptimeMillis()
            while (SystemClock.uptimeMillis() - startTime < timeoutMs) {
                if (inputStream?.available()!! > 0) {
                    val header = inputStream?.readBytes(8) ?: return null
                    if (header[0] == 0xFE && header[1] == 0xDC && header[2] == 0xBA) {
                        val flags = header[3] and 0xFF
                        val opcode = header[4] and 0xFF
                        val length = (header[5] and 0xFF) shl 8 or (header[6] and 0xFF)
                        val body = inputStream?.readBytes(length + 2) ?: return null // +2 for status + sequence
                        val status = body[0] and 0xFF
                        val sequence = body[1] and 0xFF
                        val payload = body.copyOfRange(2, body.size - 1) // Exclude status and sequence
                        return XiaomiFrame(flags, opcode, payload).apply { this.status = status }
                    }
                }
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error reading frame", e)
            null
        }
    }

    // Inner data class for frame parsing
    data class XiaomiFrame(
        val flags: Int,
        val opcode: Int,
        val payload: ByteArray,
        var status: Int = -1
    )

    fun disconnect() {
        synchronized(connectionLock) {
            isAuthenticated = false
            try {
                bluetoothSocket?.close()
            } catch (e: Exception) {
                // Ignore
            }
            bluetoothSocket = null
            outputStream = null
            inputStream = null
            connectionStateSubject.value = BluetoothConnectionState.DISCONNECTED
            ancModeSubject.value = AncMode.OFF
            batteryInfoSubject.value = BatteryData()
            Log.d(TAG, "Disconnected")
        }
    }

    fun getConnectionState(): BluetoothConnectionState {
        return connectionStateSubject.value
    }
}
