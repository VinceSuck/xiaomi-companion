package com.redmi.buds.widget.protocol

import com.redmi.buds.widget.device.AncMode
import com.redmi.buds.widget.device.BatteryInfo

/**
 * Wire protocol helpers for Xiaomi/Redmi earbuds (REDMI Buds 8 Lite).
 *
 * The protocol is reverse engineered from community projects (Gadgetbridge,
 * XiaomayEarbudsWin, PairFree). Frames look like:
 *
 * ```
 * FE DC BA | flags | opcode | lengthHi lengthLo | payload... | EF
 * ```
 *
 * Request payloads start with a one-byte sequence number followed by command data.
 * Response payloads start with `status` and `sequence`, followed by TLV data.
 */
object XiaomiProtocol {
    const val SERVICE_UUID = "0000FD2D-0000-1000-8000-00805F9B34FB"

    const val HEADER_0 = 0xFE
    const val HEADER_1 = 0xDC
    const val HEADER_2 = 0xBA
    const val FOOTER = 0xEF

    /** 3 header bytes + flags + opcode + 2 length bytes. */
    const val HEADER_SIZE = 7
    /** Header + footer overhead for a frame. */
    const val FRAME_OVERHEAD = 8

    const val FLAG_COMMAND = 0x80
    const val FLAG_WANTS_ANSWER = 0x40

    const val OPCODE_GET_TARGET_INFO = 0x02
    const val OPCODE_SET_TARGET_INFO = 0x08
    const val OPCODE_GET_DEVICE_RUN_INFO = 0x09
    const val OPCODE_AUTH = 0x11

    const val TLV_VENDOR_ID = 0x01
    const val TLV_PRODUCT_ID = 0x02
    const val TLV_DEVICE_NAME = 0x03
    const val TLV_BATTERY = 0x07
    const val TLV_NOISE_STATE = 0x09

    const val SET_TARGET_INFO_TYPE_ANC = 0x04
    const val BATTERY_UNKNOWN = 0xFF

    data class Frame(
        val flags: Int,
        val opcode: Int,
        val payload: ByteArray
    )

    data class Tlv(
        val type: Int,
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
        val name: String? = null
    )

    data class RunInfo(
        val battery: BatteryInfo? = null,
        val ancMode: AncMode? = null
    )

    /** Encodes a complete frame. */
    fun encodeFrame(flags: Int, opcode: Int, payload: ByteArray): ByteArray {
        val frame = ByteArray(FRAME_OVERHEAD + payload.size)
        frame[0] = HEADER_0.toByte()
        frame[1] = HEADER_1.toByte()
        frame[2] = HEADER_2.toByte()
        frame[3] = flags.toByte()
        frame[4] = opcode.toByte()
        frame[5] = (payload.size shr 8).toByte()
        frame[6] = payload.size.toByte()
        payload.copyInto(frame, HEADER_SIZE)
        frame[frame.size - 1] = FOOTER.toByte()
        return frame
    }

    /**
     * Validates a frame header and returns the total expected frame size
     * (header + payload + footer), or null if the header is invalid.
     */
    fun frameLength(header: ByteArray): Int? {
        if (header.size < HEADER_SIZE) return null
        if (byte(header[0]) != HEADER_0 || byte(header[1]) != HEADER_1 || byte(header[2]) != HEADER_2) {
            return null
        }
        val payloadLength = (byte(header[5]) shl 8) or byte(header[6])
        if (payloadLength > MAX_PAYLOAD_LENGTH) return null
        return FRAME_OVERHEAD + payloadLength
    }

    /** Decodes one complete frame. Returns null on malformed input. */
    fun decodeFrame(bytes: ByteArray): Frame? {
        if (bytes.size < FRAME_OVERHEAD) return null
        val expectedSize = frameLength(bytes) ?: return null
        if (bytes.size != expectedSize) return null
        if (byte(bytes[bytes.size - 1]) != FOOTER) return null

        val flags = byte(bytes[3])
        val opcode = byte(bytes[4])
        val payloadLength = expectedSize - FRAME_OVERHEAD
        val payload = bytes.copyOfRange(HEADER_SIZE, HEADER_SIZE + payloadLength)
        return Frame(flags, opcode, payload)
    }

    /** Parses a sequence of length-prefixed TLVs: `length | type | value...`. */
    fun parseTlvs(body: ByteArray): List<Tlv> {
        val result = mutableListOf<Tlv>()
        var offset = 0
        while (offset + 2 <= body.size) {
            val length = byte(body[offset])
            val type = byte(body[offset + 1])
            offset += 2
            if (offset + length > body.size) break
            result += Tlv(type, body.copyOfRange(offset, offset + length))
            offset += length
        }
        return result
    }

    /**
     * Parses a single battery byte:
     * bit 7 = charging flag, bits 0-6 = percentage, 0xFF = unknown.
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

    /** Parses the 3-byte battery TLV value (left, right, case). */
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
     * Merges a freshly parsed battery reading with the previous one so that
     * a missing/unknown reading does not erase a known value.
     */
    fun mergeBattery(previous: BatteryInfo, parsed: BatteryInfo): BatteryInfo = BatteryInfo(
        left = parsed.left.takeIf { it > 0 } ?: previous.left,
        right = parsed.right.takeIf { it > 0 } ?: previous.right,
        case = parsed.case.takeIf { it > 0 } ?: previous.case,
        leftCharging = if (parsed.left > 0) parsed.leftCharging else previous.leftCharging,
        rightCharging = if (parsed.right > 0) parsed.rightCharging else previous.rightCharging,
        caseCharging = if (parsed.case > 0) parsed.caseCharging else previous.caseCharging
    )

    /** Parses GET_TARGET_INFO TLV data. */
    fun parseTargetInfo(data: ByteArray): DeviceInfo {
        var info = DeviceInfo()
        for (tlv in parseTlvs(data)) {
            info = when (tlv.type) {
                TLV_VENDOR_ID -> info.copy(vendorId = tlv.value.toHex())
                TLV_PRODUCT_ID -> info.copy(productId = tlv.value.toHex())
                TLV_DEVICE_NAME -> info.copy(
                    name = tlv.value.toString(Charsets.UTF_8).trim('\u0000', ' ')
                )
                else -> info
            }
        }
        return info
    }

    /** Parses GET_DEVICE_RUN_INFO TLV data (battery and noise state). */
    fun parseRunInfo(data: ByteArray, previousBattery: BatteryInfo = BatteryInfo()): RunInfo {
        var battery: BatteryInfo? = null
        var ancMode: AncMode? = null
        for (tlv in parseTlvs(data)) {
            when (tlv.type) {
                TLV_BATTERY -> {
                    val parsed = parseBatteryValue(tlv.value)
                    if (parsed != null) {
                        battery = mergeBattery(previousBattery, parsed)
                    }
                }
                TLV_NOISE_STATE -> {
                    if (tlv.value.isNotEmpty()) {
                        ancMode = AncMode.fromNoiseState(byte(tlv.value[0]))
                    }
                }
            }
        }
        return RunInfo(battery = battery, ancMode = ancMode)
    }

    /** Payload for simple GET requests: just the sequence byte. */
    fun requestPayload(sequence: Int): ByteArray = byteArrayOf((sequence and 0xFF).toByte())

    /** Payload for SET_TARGET_INFO ANC mode switch: `sequence | 0x04 | mode`. */
    fun setAncPayload(sequence: Int, mode: AncMode): ByteArray = byteArrayOf(
        (sequence and 0xFF).toByte(),
        SET_TARGET_INFO_TYPE_ANC.toByte(),
        mode.protocolByte
    )

    /** Payload for the authentication challenge: `sequence | challenge`. */
    fun authPayload(sequence: Int, challenge: ByteArray): ByteArray =
        byteArrayOf((sequence and 0xFF).toByte()) + challenge

    /** Status byte from a response payload, or null if empty. */
    fun responseStatus(payload: ByteArray): Int? =
        if (payload.isEmpty()) null else byte(payload[0])

    /** Body bytes following status + sequence in a response payload. */
    fun responseData(payload: ByteArray): ByteArray =
        if (payload.size > 2) payload.copyOfRange(2, payload.size) else ByteArray(0)

    fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it) }

    private fun byte(value: Byte): Int = value.toInt() and 0xFF

    private const val MAX_PAYLOAD_LENGTH = 4096
}
