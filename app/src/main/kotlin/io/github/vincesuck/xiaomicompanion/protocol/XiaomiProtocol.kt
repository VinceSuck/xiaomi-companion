package io.github.vincesuck.xiaomicompanion.protocol

import io.github.vincesuck.xiaomicompanion.device.AncMode
import io.github.vincesuck.xiaomicompanion.device.BatteryInfo
import io.github.vincesuck.xiaomicompanion.device.BudsConfig
import io.github.vincesuck.xiaomicompanion.device.EqBand
import io.github.vincesuck.xiaomicompanion.device.GestureActions
import io.github.vincesuck.xiaomicompanion.device.GestureBindings
import io.github.vincesuck.xiaomicompanion.device.GestureType

/**
 * Wire protocol for the Xiaomi/Redmi Buds control channel (REDMI Buds 8 Lite).
 *
 * Transport is Bluetooth Classic RFCOMM (SPP) on service UUID
 * `0000fd2d-0000-1000-8000-00805f9b34fb`, NOT BLE/GATT.
 *
 * References (protocol facts, no code copied):
 * - Apechi/XiaomayEarbudsWin (MIT) `docs/PROTOCOL.md` and `src-tauri/src/bt`
 * - Gadgetbridge `service/devices/redmibuds` (AGPL-3.0) protocol reference
 *
 * Frame layout (all multi-byte integers big-endian):
 * ```
 * FE DC BA | type | opcode | payloadLenHi payloadLenLo | [00 if response] | seq | payload... | EF
 * ```
 * `payloadLen` counts the sequence byte plus the optional `00` response pad.
 * Therefore a complete frame is always `payloadLen + 8` bytes long.
 */
object XiaomiProtocol {
    const val SERVICE_UUID = "0000fd2d-0000-1000-8000-00805f9b34fb"

    /** Fallback service UUIDs the official app probes (SPP, then XiaoAI). */
    const val SERVICE_UUID_SPP = "00001101-0000-1000-8000-00805f9b34fb"
    const val SERVICE_UUID_XIAOAI = "00001101-0000-1000-8000-008584d01810"

    const val HEADER_0 = 0xFE
    const val HEADER_1 = 0xDC
    const val HEADER_2 = 0xBA
    const val TRAILER = 0xEF

    const val TYPE_PHONE_REQUEST = 0xC4
    const val TYPE_RESPONSE = 0x04
    const val TYPE_EARBUDS_REQUEST = 0xC0
    const val TYPE_EARBUDS_NOTIFY = 0xC7

    const val OPCODE_GET_DEVICE_INFO = 0x02
    const val OPCODE_ANC = 0x08
    const val OPCODE_GET_DEVICE_RUN_INFO = 0x09
    const val OPCODE_REPORT_STATUS = 0x0E
    const val OPCODE_AUTH_CHALLENGE = 0x50
    const val OPCODE_AUTH_CONFIRM = 0x51
    const val OPCODE_SET_CONFIG = 0xF2
    const val OPCODE_GET_CONFIG = 0xF3
    const val OPCODE_NOTIFY_CONFIG = 0xF4

    const val ANC_SUBCOMMAND_AMBIENT = 0x04
    const val ANC_SUBCOMMAND_EAR_DETECTION = 0x06

    const val CONFIG_GESTURES = 0x02
    const val CONFIG_AUTO_ANSWER = 0x03
    const val CONFIG_DOUBLE_CONNECTION = 0x04
    const val CONFIG_EAR_DETECTION = 0x06
    const val CONFIG_EQ_PRESET = 0x07
    const val CONFIG_SOUND_CONTROL = 0x0B
    const val CONFIG_ADAPTIVE_ANC = 0x25
    const val CONFIG_ADAPTIVE_SOUND = 0x29
    const val CONFIG_CUSTOMIZED_ANC = 0x3B

    /** Find-my-earbuds ring command `[state, side]` (1 ring / 0 stop; side 1 left, 2 right, 3 both). */
    const val CONFIG_FIND_EARBUDS = 0x09
    /** Long-press noise-cycle bitmasks `[left, right]` (bit0 Off, bit1 ANC, bit2 Transparency). */
    const val CONFIG_LONG_PRESS_CYCLE = 0x0A
    /** In-case/worn bitmap (read-only): bit0 right in case, bit1 left in case, bit2 right worn, bit3 left worn. */
    const val CONFIG_IN_CASE = 0x0C
    /** Serial number, ASCII (config 39). */
    const val CONFIG_SERIAL_NUMBER = 0x27
    /** Low-latency / game mode toggle (config 47). */
    const val CONFIG_LOW_LATENCY = 0x2F
    /** Custom equalizer curve + report (config 55); see parseCustomEqReport. */
    const val CONFIG_CUSTOM_EQ = 0x37

    const val BATTERY_UNKNOWN = 0xFF

    data class Message(
        val type: Int,
        val opcode: Int,
        val sequence: Int,
        val payload: ByteArray
    )

    data class Tlv(
        val index: Int,
        val value: ByteArray
    )

    data class BatteryLevel(
        val level: Int,
        val charging: Boolean,
        val known: Boolean
    )

    data class DeviceInfo(
        val vendorId: String? = null,
        val productId: String? = null,
        val name: String? = null,
        val firmware: String? = null
    )

    data class DeviceInfoResult(
        val info: DeviceInfo,
        val battery: BatteryInfo? = null
    )

    data class RunInfo(
        val battery: BatteryInfo? = null,
        val ancMode: AncMode? = null,
        val wearing: Boolean? = null
    )

    data class NotifyInfo(
        val ancMode: AncMode? = null,
        val strength: Int? = null,
        val inCaseStatus: Int? = null
    )

    data class ConfigUpdate(
        val configId: Int,
        val config: BudsConfig
    )

    fun isRequestType(type: Int): Boolean = (type and 0x40) != 0

    /** Encodes a complete protocol frame. */
    fun encode(message: Message): ByteArray {
        val request = isRequestType(message.type)
        val extra = if (request) 1 else 2
        val declaredLength = message.payload.size + extra
        val frame = ByteArray(7 + extra + message.payload.size + 1)
        frame[0] = HEADER_0.toByte()
        frame[1] = HEADER_1.toByte()
        frame[2] = HEADER_2.toByte()
        frame[3] = message.type.toByte()
        frame[4] = message.opcode.toByte()
        frame[5] = (declaredLength shr 8).toByte()
        frame[6] = (declaredLength and 0xFF).toByte()
        var offset = 7
        if (!request) {
            frame[offset++] = 0x00
        }
        frame[offset++] = message.sequence.toByte()
        message.payload.copyInto(frame, offset)
        offset += message.payload.size
        frame[offset] = TRAILER.toByte()
        return frame
    }

    /** Decodes exactly one complete frame, or returns null on malformed input. */
    fun decode(bytes: ByteArray): Message? {
        if (bytes.size < 9) return null
        if (byte(bytes[0]) != HEADER_0 || byte(bytes[1]) != HEADER_1 || byte(bytes[2]) != HEADER_2) {
            return null
        }
        if (byte(bytes[bytes.size - 1]) != TRAILER) return null
        val type = byte(bytes[3])
        val declaredLength = (byte(bytes[5]) shl 8) or byte(bytes[6])
        if (declaredLength + 8 != bytes.size) return null
        val request = isRequestType(type)
        val payloadOffset = 3 + if (request) 5 else 6
        if (bytes.size <= payloadOffset) return null
        val sequence = byte(bytes[payloadOffset - 1])
        val payload = bytes.copyOfRange(payloadOffset, bytes.size - 1)
        return Message(type, byte(bytes[4]), sequence, payload)
    }

    /**
     * Incremental stream decoder. RFCOMM is a byte stream: frames may be split
     * across reads, several frames may arrive together, and payload bytes may
     * legitimately contain the header sequence. Frames are delimited by their
     * declared length; scanning for the header is only used to resync.
     */
    class FrameDecoder {
        private var buffer = ByteArray(0)

        fun push(chunk: ByteArray): List<Message> {
            if (chunk.isEmpty()) return emptyList()
            buffer += chunk
            val messages = mutableListOf<Message>()

            while (true) {
                val start = indexOfHeader(buffer)
                if (start < 0) {
                    val keep = minOf(buffer.size, 2)
                    if (keep < buffer.size) buffer = buffer.copyOfRange(buffer.size - keep, buffer.size)
                    break
                }
                if (start > 0) buffer = buffer.copyOfRange(start, buffer.size)
                if (buffer.size < 7) break

                val type = byte(buffer[3])
                val declaredLength = (byte(buffer[5]) shl 8) or byte(buffer[6])
                val minDeclared = if (isRequestType(type)) 1 else 2
                if (declaredLength < minDeclared || declaredLength + 8 > MAX_FRAME_LENGTH) {
                    buffer = buffer.copyOfRange(3, buffer.size)
                    continue
                }
                val total = declaredLength + 8
                if (buffer.size < total) break
                if (byte(buffer[total - 1]) != TRAILER) {
                    buffer = buffer.copyOfRange(3, buffer.size)
                    continue
                }
                val frame = buffer.copyOfRange(0, total)
                decode(frame)?.let(messages::add)
                buffer = buffer.copyOfRange(total, buffer.size)
            }
            return messages
        }

        private fun indexOfHeader(bytes: ByteArray): Int {
            for (i in 0..bytes.size - 3) {
                if (byte(bytes[i]) == HEADER_0 &&
                    byte(bytes[i + 1]) == HEADER_1 &&
                    byte(bytes[i + 2]) == HEADER_2
                ) return i
            }
            return -1
        }
    }

    // ---- Authentication (custom SAFER+, 128-bit key, 8 rounds) -----------

    const val AUTH_CHALLENGE_SIZE = 16

    fun encodeStartAuthentication(sequence: Int, randomChallenge: ByteArray): Message {
        require(randomChallenge.size == AUTH_CHALLENGE_SIZE)
        return Message(
            type = TYPE_PHONE_REQUEST,
            opcode = OPCODE_AUTH_CHALLENGE,
            sequence = sequence,
            payload = byteArrayOf(0x01) + randomChallenge
        )
    }

    /** Response to the earbuds' challenge; must reuse the earbuds' sequence. */
    fun encodeChallengeResponse(sequence: Int, challenge: ByteArray): Message {
        require(challenge.size == AUTH_CHALLENGE_SIZE)
        val answer = SaferPlus.computeChallengeResponse(challenge)
        return Message(
            type = TYPE_RESPONSE,
            opcode = OPCODE_AUTH_CHALLENGE,
            sequence = sequence,
            payload = byteArrayOf(0x01) + answer
        )
    }

    fun encodeAuthConfirm(sequence: Int): Message = Message(
        type = TYPE_PHONE_REQUEST,
        opcode = OPCODE_AUTH_CONFIRM,
        sequence = sequence,
        payload = byteArrayOf(0x01, 0x00)
    )

    fun encodeAuthConfirmResponse(sequence: Int): Message = Message(
        type = TYPE_RESPONSE,
        opcode = OPCODE_AUTH_CONFIRM,
        sequence = sequence,
        payload = byteArrayOf(0x01)
    )

    // ---- Commands ---------------------------------------------------------

    fun encodeGetDeviceInfo(sequence: Int): Message = Message(
        type = TYPE_PHONE_REQUEST,
        opcode = OPCODE_GET_DEVICE_INFO,
        sequence = sequence,
        payload = byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())
    )

    fun encodeGetDeviceRunInfo(sequence: Int): Message = Message(
        type = TYPE_PHONE_REQUEST,
        opcode = OPCODE_GET_DEVICE_RUN_INFO,
        sequence = sequence,
        payload = byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())
    )

    fun encodeSetAncMode(sequence: Int, mode: AncMode): Message = Message(
        type = TYPE_PHONE_REQUEST,
        opcode = OPCODE_ANC,
        sequence = sequence,
        payload = byteArrayOf(0x02, ANC_SUBCOMMAND_AMBIENT.toByte(), mode.protocolByte)
    )

    fun encodeSetEarDetection(sequence: Int, enabled: Boolean): Message = Message(
        type = TYPE_PHONE_REQUEST,
        opcode = OPCODE_ANC,
        sequence = sequence,
        payload = byteArrayOf(
            0x02,
            ANC_SUBCOMMAND_EAR_DETECTION.toByte(),
            if (enabled) 0x01 else 0x00
        )
    )

    /** GET_CONFIG payload `{0x00, configId}`. */
    fun encodeGetConfig(sequence: Int, configId: Int): Message = Message(
        type = TYPE_PHONE_REQUEST,
        opcode = OPCODE_GET_CONFIG,
        sequence = sequence,
        payload = byteArrayOf(0x00, configId.toByte())
    )

    /**
     * SET_CONFIG payload `{lenLo, lenHi, configId, values...}` where `lenLo`
     * counts the config id plus the value bytes.
     */
    fun encodeSetConfig(sequence: Int, configId: Int, values: ByteArray): Message {
        require(values.isNotEmpty()) { "Config values must not be empty" }
        val payload = ByteArray(3 + values.size)
        payload[0] = ((values.size + 2) and 0xFF).toByte()
        payload[1] = (((values.size + 2) shr 8) and 0xFF).toByte()
        payload[2] = configId.toByte()
        values.copyInto(payload, 3)
        return Message(
            type = TYPE_PHONE_REQUEST,
            opcode = OPCODE_SET_CONFIG,
            sequence = sequence,
            payload = payload
        )
    }

    fun encodeSetEqPreset(sequence: Int, preset: Int): Message =
        encodeSetConfig(sequence, CONFIG_EQ_PRESET, byteArrayOf(preset.toByte()))

    fun encodeSetBooleanConfig(sequence: Int, configId: Int, enabled: Boolean): Message =
        encodeSetConfig(sequence, configId, byteArrayOf(if (enabled) 0x01 else 0x00))

    /**
     * SET_CONFIG gesture payload `{0x05, 0x00, 0x02, interaction, left, right}`.
     * The untouched side is sent as `0xFF`.
     */
    fun encodeSetGesture(
        sequence: Int,
        type: GestureType,
        leftSide: Boolean,
        action: Int
    ): Message {
        val left = if (leftSide) action else GestureActions.UNSET
        val right = if (leftSide) GestureActions.UNSET else action
        val payload = byteArrayOf(
            type.protocolType.toByte(),
            left.toByte(),
            right.toByte()
        )
        return encodeSetConfig(sequence, CONFIG_GESTURES, payload)
    }

    /** Find-my-earbuds values `[state, side]` for [encodeSetConfig]. */
    fun findEarbudsValues(ringing: Boolean, side: Int): ByteArray = byteArrayOf(
        if (ringing) 0x01 else 0x00,
        side.toByte()
    )

    const val FIND_LEFT = 1
    const val FIND_RIGHT = 2
    const val FIND_BOTH = 3

    /** Long-press cycle bitmask bits (config 0x0A). */
    const val LONG_PRESS_OFF = 0x01
    const val LONG_PRESS_ANC = 0x02
    const val LONG_PRESS_TRANSPARENCY = 0x04

    /**
     * Custom EQ write values: `[1, 10, 1, 1, 1, 0, count]` followed per band
     * by a big-endian u16 frequency and a signed gain byte (negative gains
     * are stored as `128 + abs(gain)`).
     */
    fun encodeCustomEqValues(bands: List<EqBand>): ByteArray {
        val payload = ByteArray(7 + bands.size * 3)
        payload[0] = 1
        payload[1] = 10 // custom-curve preset selector
        payload[2] = 1
        payload[3] = 1
        payload[4] = 1
        payload[6] = bands.size.toByte()
        bands.forEachIndexed { i, band ->
            val off = 7 + i * 3
            payload[off] = ((band.frequencyHz shr 8) and 0xFF).toByte()
            payload[off + 1] = (band.frequencyHz and 0xFF).toByte()
            payload[off + 2] = encodeEqGain(band.gain)
        }
        return payload
    }

    /** Custom EQ reset values `[4, 1, 1, 1]`. */
    fun encodeResetCustomEqValues(): ByteArray = byteArrayOf(4, 1, 1, 1)

    fun encodeEqGain(gain: Int): Byte =
        if (gain < 0) (128 + (-gain)).toByte() else gain.toByte()

    fun decodeEqGain(value: Int): Int =
        if (value and 0xFF >= 128) 128 - (value and 0xFF) else value and 0xFF

    fun encodeStatusAck(sequence: Int): Message = Message(
        type = TYPE_RESPONSE,
        opcode = OPCODE_REPORT_STATUS,
        sequence = sequence,
        payload = ByteArray(0)
    )

    fun encodeNotifyConfigAck(sequence: Int): Message = Message(
        type = TYPE_RESPONSE,
        opcode = OPCODE_NOTIFY_CONFIG,
        sequence = sequence,
        payload = ByteArray(0)
    )

    // ---- Parsing ----------------------------------------------------------

    /**
     * Parses a standard TLV stream: `[len][index][data...]`, where `len`
     * counts the index byte plus the data bytes (`next = offset + len + 1`).
     */
    fun parseTlvs(body: ByteArray): List<Tlv> {
        val result = mutableListOf<Tlv>()
        var offset = 0
        while (offset + 2 <= body.size) {
            val length = byte(body[offset])
            if (length < 1) break
            val end = offset + length + 1
            if (end > body.size) break
            val index = byte(body[offset + 1])
            val value = body.copyOfRange(offset + 2, end)
            result += Tlv(index, value)
            offset = end
        }
        return result
    }

    /**
     * Parses one battery byte: bit 7 = charging, bits 0-6 = percentage,
     * `0xFF` = unknown.
     */
    fun parseBatteryByte(raw: Int): BatteryLevel {
        val value = raw and 0xFF
        if (value == BATTERY_UNKNOWN) {
            return BatteryLevel(level = 0, charging = false, known = false)
        }
        val charging = (value and 0x80) != 0
        val level = (value and 0x7F).coerceIn(0, 100)
        return BatteryLevel(level = level, charging = charging, known = true)
    }

    /** Parses the 3-byte battery value: left, right, case. */
    fun parseBatteryValue(value: ByteArray): BatteryInfo? {
        if (value.size < 3) return null
        val left = parseBatteryByte(byte(value[0]))
        val right = parseBatteryByte(byte(value[1]))
        val case = parseBatteryByte(byte(value[2]))
        return BatteryInfo(
            left = left.level,
            right = right.level,
            case = case.level,
            leftCharging = left.charging,
            rightCharging = right.charging,
            caseCharging = case.charging
        )
    }

    /**
     * Merges a freshly parsed battery reading with the previous one so a
     * missing/unknown reading does not erase a known value.
     */
    fun mergeBattery(previous: BatteryInfo, parsed: BatteryInfo): BatteryInfo = BatteryInfo(
        left = parsed.left.takeIf { it > 0 } ?: previous.left,
        right = parsed.right.takeIf { it > 0 } ?: previous.right,
        case = parsed.case.takeIf { it > 0 } ?: previous.case,
        leftCharging = if (parsed.left > 0) parsed.leftCharging else previous.leftCharging,
        rightCharging = if (parsed.right > 0) parsed.rightCharging else previous.rightCharging,
        caseCharging = if (parsed.case > 0) parsed.caseCharging else previous.caseCharging
    )

    /** Parses a GET_DEVICE_INFO response (firmware, VID/PID, battery). */
    fun parseDeviceInfo(data: ByteArray): DeviceInfoResult {
        var info = DeviceInfo()
        var battery: BatteryInfo? = null
        for (tlv in parseTlvs(data)) {
            when (tlv.index) {
                0x01 -> if (tlv.value.size >= 4) {
                    val fw = tlv.value
                    info = info.copy(
                        firmware = "${(byte(fw[0]) shr 4) and 0xF}.${byte(fw[0]) and 0xF}." +
                            "${(byte(fw[1]) shr 4) and 0xF}.${byte(fw[1]) and 0xF}"
                    )
                }
                0x03 -> if (tlv.value.size >= 4) {
                    val vp = tlv.value
                    info = info.copy(
                        vendorId = vp.copyOfRange(0, 2).toHex(),
                        productId = vp.copyOfRange(2, 4).toHex()
                    )
                }
                0x07 -> battery = parseBatteryValue(tlv.value) ?: battery
            }
        }
        return DeviceInfoResult(info, battery)
    }

    /** Parses GET_DEVICE_RUN_INFO (index 0x09 noise mode, 0x0A wearing). */
    fun parseRunInfo(data: ByteArray, @Suppress("UNUSED_PARAMETER") previousBattery: BatteryInfo = BatteryInfo()): RunInfo {
        var ancMode: AncMode? = null
        var wearing: Boolean? = null
        for (tlv in parseTlvs(data)) {
            when (tlv.index) {
                0x09 -> if (tlv.value.isNotEmpty()) {
                    ancMode = AncMode.fromNoiseState(byte(tlv.value[0]))
                }
                0x0A -> if (tlv.value.isNotEmpty()) {
                    wearing = byte(tlv.value[0]) == 0x00
                }
            }
        }
        return RunInfo(battery = null, ancMode = ancMode, wearing = wearing)
    }

    /** Parses an unsolicited REPORT_STATUS push (battery index 0x00, ANC 0x04). */
    fun parseDeviceUpdate(data: ByteArray, previousBattery: BatteryInfo = BatteryInfo()): RunInfo {
        var battery: BatteryInfo? = null
        var ancMode: AncMode? = null
        for (tlv in parseTlvs(data)) {
            when (tlv.index) {
                0x00, 0x07 -> {
                    val parsed = parseBatteryValue(tlv.value)
                    if (parsed != null) battery = mergeBattery(previousBattery, parsed)
                }
                0x04, 0x09 -> if (tlv.value.isNotEmpty()) {
                    ancMode = AncMode.fromNoiseState(byte(tlv.value[0]))
                }
            }
        }
        return RunInfo(battery = battery, ancMode = ancMode)
    }

    /**
     * Parses NOTIFY_CONFIG `[len][?][index][data...]`. Index `0x0B` carries
     * ambient sound control: first data byte is the mode, second is strength.
     */
    fun parseNotifyConfig(data: ByteArray): NotifyInfo {
        var ancMode: AncMode? = null
        var strength: Int? = null
        var inCaseStatus: Int? = null
        var offset = 0
        while (offset + 2 < data.size) {
            val length = byte(data[offset])
            if (length < 2) break
            val end = minOf(offset + length + 1, data.size)
            val index = byte(data[offset + 2])
            if (index == CONFIG_SOUND_CONTROL && offset + 3 < data.size) {
                ancMode = AncMode.fromNoiseState(byte(data[offset + 3]))
                if (offset + 4 < end) strength = byte(data[offset + 4])
            }
            if (index == CONFIG_IN_CASE && offset + 3 < data.size) {
                inCaseStatus = byte(data[offset + 3])
            }
            offset += length + 1
        }
        return NotifyInfo(ancMode, strength, inCaseStatus)
    }

    /**
     * Parses a GET_CONFIG response payload `{?, ?, configId, values...}` and
     * applies it to [previous]. Partial or unrelated replies return null so
     * cached settings are not wiped.
     */
    fun parseConfig(data: ByteArray, previous: BudsConfig = BudsConfig()): ConfigUpdate? {
        if (data.size < 4) return null
        val configId = byte(data[2])
        val values = data.copyOfRange(3, data.size)
        val updated = when (configId) {
            CONFIG_EQ_PRESET -> if (values.isNotEmpty()) {
                previous.copy(eqPreset = byte(values[0]))
            } else {
                previous
            }
            CONFIG_GESTURES -> previous.copy(
                gestures = parseGestureBindings(values, previous.gestures)
            )
            CONFIG_EAR_DETECTION -> previous.copy(
                earDetection = parseBool(values) ?: previous.earDetection
            )
            CONFIG_DOUBLE_CONNECTION -> previous.copy(
                doubleConnection = parseBool(values) ?: previous.doubleConnection
            )
            CONFIG_AUTO_ANSWER -> previous.copy(
                autoAnswer = parseBool(values) ?: previous.autoAnswer
            )
            CONFIG_ADAPTIVE_SOUND -> previous.copy(
                adaptiveSound = parseBool(values) ?: previous.adaptiveSound
            )
            CONFIG_ADAPTIVE_ANC -> previous.copy(
                adaptiveAnc = parseBool(values) ?: previous.adaptiveAnc
            )
            CONFIG_CUSTOMIZED_ANC -> previous.copy(
                customizedAnc = parseBool(values) ?: previous.customizedAnc
            )
            CONFIG_LOW_LATENCY -> previous.copy(
                lowLatency = parseBool(values) ?: previous.lowLatency
            )
            CONFIG_SERIAL_NUMBER -> previous.copy(
                serialNumber = parseSerialNumber(values) ?: previous.serialNumber
            )
            CONFIG_IN_CASE -> if (values.isNotEmpty()) {
                previous.copy(inCaseStatus = byte(values[0]))
            } else {
                previous
            }
            CONFIG_LONG_PRESS_CYCLE -> if (values.size >= 2) {
                previous.copy(
                    longPressCycleLeft = byte(values[0]),
                    longPressCycleRight = byte(values[1])
                )
            } else {
                previous
            }
            CONFIG_CUSTOM_EQ -> previous.copy(
                customEqBands = parseCustomEqReport(values) ?: previous.customEqBands
            )
            CONFIG_SOUND_CONTROL -> if (values.size >= 2) {
                when (byte(values[0])) {
                    1 -> previous.copy(effectStrengthAnc = byte(values[1]))
                    2 -> previous.copy(effectStrengthTransparency = byte(values[1]))
                    else -> previous
                }
            } else {
                previous
            }
            else -> return null
        }
        return ConfigUpdate(configId, updated)
    }

    /** ASCII serial number with NULs dropped; null when nothing printable. */
    fun parseSerialNumber(values: ByteArray): String? {
        val text = values.map { (it.toInt() and 0xFF).toChar() }
            .filter { it.code in 32..126 }
            .joinToString("")
            .trim()
        return text.takeIf { it.isNotEmpty() }
    }

    /**
     * Parses a custom-EQ report (config 0x37): `[1, mode, maxDb, min,
     * id, nameLen, name..., bandCount]` then per band a big-endian u16
     * frequency and a signed gain byte. Returns null for non-reports
     * (e.g. the single `00` byte unsupported ids answer with).
     */
    fun parseCustomEqReport(values: ByteArray): List<EqBand>? {
        if (values.size < 8 || byte(values[0]) != 1) return null
        val nameLength = byte(values[5])
        val countOffset = 6 + nameLength
        if (countOffset >= values.size) return null
        val count = byte(values[countOffset])
        val bandsStart = countOffset + 1
        if (bandsStart + count * 3 > values.size) return null
        return (0 until count).map { i ->
            val off = bandsStart + i * 3
            EqBand(
                index = i,
                gain = decodeEqGain(byte(values[off + 2])),
                frequencyHz = (byte(values[off]) shl 8) or byte(values[off + 1])
            )
        }
    }

    /**
     * Parses gesture groups `(interactionType, left, right)` and merges them
     * into [previous] so partial responses keep already-known slots.
     */
    fun parseGestureBindings(
        values: ByteArray,
        previous: GestureBindings? = null
    ): GestureBindings {
        var result = previous ?: GestureBindings()
        var offset = 0
        while (offset + 2 < values.size) {
            val type = when (byte(values[offset])) {
                GestureType.SINGLE.protocolType -> GestureType.SINGLE
                GestureType.DOUBLE.protocolType -> GestureType.DOUBLE
                GestureType.TRIPLE.protocolType -> GestureType.TRIPLE
                GestureType.LONG.protocolType -> GestureType.LONG
                else -> null
            }
            if (type != null) {
                result = result
                    .with(type, leftSide = true, action = byte(values[offset + 1]))
                    .with(type, leftSide = false, action = byte(values[offset + 2]))
            }
            offset += 3
        }
        return result
    }

    private fun parseBool(values: ByteArray): Boolean? =
        if (values.isNotEmpty()) byte(values[0]) == 1 else null

    fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it) }

    private fun byte(value: Byte): Int = value.toInt() and 0xFF

    private const val MAX_FRAME_LENGTH = 4096
}

/**
 * Kotlin port of the custom Bluetooth SAFER+ variant used by the Redmi Buds
 * authentication handshake (128-bit key, 8 rounds). Based on the protocol
 * description in XiaomayEarbudsWin (MIT) and verified against its published
 * challenge/response test vectors.
 */
object SaferPlus {
    private const val PATTERN = 0x9999
    private const val BLOCK_SIZE = 16

    private val SEQ = byteArrayOf(
        0x11, 0x22, 0x33, 0x33, 0x22, 0x11, 0x11, 0x22,
        0x33, 0x33, 0x22, 0x11, 0x11, 0x22, 0x33, 0x33
    )

    private val COEFFICIENTS = arrayOf(
        intArrayOf(2, 1, 1, 1, 4, 2, 1, 1, 2, 2, 4, 2, 4, 4, 16, 8),
        intArrayOf(2, 1, 1, 1, 4, 2, 1, 1, 1, 1, 2, 1, 2, 2, 8, 4),
        intArrayOf(1, 1, 4, 2, 2, 2, 4, 2, 16, 8, 4, 4, 2, 1, 1, 1),
        intArrayOf(1, 1, 4, 2, 1, 1, 2, 1, 8, 4, 2, 2, 2, 1, 1, 1),
        intArrayOf(16, 8, 2, 2, 4, 2, 4, 4, 1, 1, 4, 2, 1, 1, 2, 1),
        intArrayOf(8, 4, 1, 1, 2, 1, 2, 2, 1, 1, 4, 2, 1, 1, 2, 1),
        intArrayOf(2, 2, 4, 2, 4, 4, 16, 8, 2, 1, 1, 1, 4, 2, 1, 1),
        intArrayOf(1, 1, 2, 1, 2, 2, 8, 4, 2, 1, 1, 1, 4, 2, 1, 1),
        intArrayOf(4, 2, 4, 4, 16, 8, 2, 2, 1, 1, 2, 1, 1, 1, 4, 2),
        intArrayOf(2, 1, 2, 2, 8, 4, 1, 1, 1, 1, 2, 1, 1, 1, 4, 2),
        intArrayOf(4, 4, 16, 8, 1, 1, 2, 1, 4, 2, 1, 1, 4, 2, 2, 2),
        intArrayOf(2, 2, 8, 4, 1, 1, 2, 1, 4, 2, 1, 1, 2, 1, 1, 1),
        intArrayOf(1, 1, 2, 1, 1, 1, 4, 2, 4, 4, 16, 8, 2, 2, 4, 2),
        intArrayOf(1, 1, 2, 1, 1, 1, 4, 2, 2, 2, 8, 4, 1, 1, 2, 1),
        intArrayOf(4, 2, 1, 1, 2, 1, 1, 1, 4, 2, 2, 2, 16, 8, 4, 4),
        intArrayOf(4, 2, 1, 1, 2, 1, 1, 1, 2, 1, 1, 1, 8, 4, 2, 2)
    )

    private val biasMatrix: Array<IntArray> = Array(BLOCK_SIZE) { i ->
        IntArray(BLOCK_SIZE) { j ->
            val exponent = 17 * (i + 2) + (j + 1)
            val inner = powMod(45, exponent, 257)
            val outer = powMod(45, inner, 257)
            outer % 256
        }
    }

    private val expTab: IntArray = IntArray(256) { i ->
        if (i == 128) 0 else powMod(45, i, 257) % 256
    }

    private val logTab: IntArray = IntArray(256).also { table ->
        table[0] = 128
        for (i in 0 until 256) {
            val exp = powMod(45, i, 257)
            if (exp != 256) table[exp] = i % 256
        }
    }

    fun computeChallengeResponse(challenge: ByteArray): ByteArray {
        require(challenge.size == BLOCK_SIZE) { "Challenge must be 16 bytes" }
        val keys = keySchedule(challenge)
        return encrypt(SEQ, keys)
    }

    private fun keySchedule(keyInitIn: ByteArray): Array<ByteArray> {
        val keyInit = keyInitIn.copyOf()
        keyInit[15] = (keyInit[15].toInt() xor 6).toByte()

        val keys = Array(17) { ByteArray(BLOCK_SIZE) }
        keys[0] = keyInit

        val register = IntArray(17)
        var xor = 0
        for (i in 0 until 16) {
            val b = keyInit[i].toInt() and 0xFF
            register[i] = b
            xor = xor xor b
        }
        register[16] = xor

        for (keyIdx in 1 until 17) {
            for (i in 0 until 17) {
                val b = register[i]
                register[i] = ((b ushr 5) or ((b shl 3) and 0xFF)) and 0xFF
            }
            for (i in 0 until 16) {
                keys[keyIdx][i] = ((register[(keyIdx + i) % 17] + biasMatrix[keyIdx - 1][i]) and 0xFF).toByte()
            }
        }
        return keys
    }

    private fun encrypt(plaintext: ByteArray, keys: Array<ByteArray>): ByteArray {
        val ciphertext = plaintext.copyOf()
        for (round in 0 until 8) {
            if (round == 2) {
                for (i in 0 until BLOCK_SIZE) {
                    ciphertext[i] = if (patternBit(i)) {
                        (ciphertext[i].toInt() xor plaintext[i].toInt()).toByte()
                    } else {
                        (ciphertext[i] + plaintext[i]).toByte()
                    }
                }
            }
            for (i in 0 until BLOCK_SIZE) {
                ciphertext[i] = if (patternBit(i)) {
                    (ciphertext[i].toInt() xor keys[round * 2][i].toInt()).toByte()
                } else {
                    (ciphertext[i] + keys[round * 2][i]).toByte()
                }
            }
            for (i in 0 until BLOCK_SIZE) {
                val index = ciphertext[i].toInt() and 0xFF
                ciphertext[i] = (if (patternBit(i)) expTab[index] else logTab[index]).toByte()
            }
            for (i in 0 until BLOCK_SIZE) {
                ciphertext[i] = if (patternBit(i)) {
                    (keys[round * 2 + 1][i] + ciphertext[i]).toByte()
                } else {
                    (keys[round * 2 + 1][i].toInt() xor ciphertext[i].toInt()).toByte()
                }
            }
            val copy = ciphertext.copyOf()
            for (i in 0 until BLOCK_SIZE) {
                var sum = 0
                for (j in 0 until BLOCK_SIZE) {
                    sum += COEFFICIENTS[i][j] * copy[j].toInt()
                }
                ciphertext[i] = (sum and 0xFF).toByte()
            }
        }
        for (i in 0 until BLOCK_SIZE) {
            ciphertext[i] = if (patternBit(i)) {
                (keys[16][i].toInt() xor ciphertext[i].toInt()).toByte()
            } else {
                (keys[16][i] + ciphertext[i]).toByte()
            }
        }
        return ciphertext
    }

    private fun patternBit(i: Int): Boolean = (PATTERN and (1 shl i)) != 0

    private fun powMod(base: Int, exponent: Int, modulus: Int): Int {
        var result = 1L
        var b = (base % modulus).toLong()
        var e = exponent.toLong()
        while (e > 0) {
            if ((e and 1L) == 1L) result = (result * b) % modulus
            b = (b * b) % modulus
            e = e ushr 1
        }
        return result.toInt()
    }
}
