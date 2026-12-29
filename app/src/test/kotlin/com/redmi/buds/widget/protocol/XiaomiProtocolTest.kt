package com.redmi.buds.widget.protocol

import com.redmi.buds.widget.device.AncMode
import com.redmi.buds.widget.device.BatteryInfo
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XiaomiProtocolTest {

    @Test
    fun encodeFrameBuildsHeaderLengthAndFooter() {
        val payload = byteArrayOf(1, 2, 3)
        val frame = XiaomiProtocol.encodeFrame(0xC0, 0x08, payload)

        assertEquals(XiaomiProtocol.FRAME_OVERHEAD + payload.size, frame.size)
        assertEquals(0xFE.toByte(), frame[0])
        assertEquals(0xDC.toByte(), frame[1])
        assertEquals(0xBA.toByte(), frame[2])
        assertEquals(0xC0.toByte(), frame[3])
        assertEquals(0x08.toByte(), frame[4])
        assertEquals(0x00.toByte(), frame[5])
        assertEquals(0x03.toByte(), frame[6])
        assertArrayEquals(payload, frame.copyOfRange(7, 10))
        assertEquals(0xEF.toByte(), frame.last())
    }

    @Test
    fun encodeFrameSupportsLargePayloadLength() {
        val payload = ByteArray(300) { it.toByte() }
        val frame = XiaomiProtocol.encodeFrame(0x80, 0x02, payload)

        assertEquals(0x01.toByte(), frame[5])
        assertEquals(0x2C.toByte(), frame[6])
        assertEquals(XiaomiProtocol.FRAME_OVERHEAD + 300, frame.size)
        assertEquals(308, XiaomiProtocol.frameLength(frame))
    }

    @Test
    fun decodeFrameRoundTripsEncodedFrame() {
        val payload = byteArrayOf(0x02, 0x04, 0x01)
        val encoded = XiaomiProtocol.encodeFrame(0xC0, 0x08, payload)

        val decoded = XiaomiProtocol.decodeFrame(encoded)

        assertNotNull(decoded)
        assertEquals(0xC0, decoded!!.flags)
        assertEquals(0x08, decoded.opcode)
        assertArrayEquals(payload, decoded.payload)
    }

    @Test
    fun decodeFrameRejectsMalformedInput() {
        val valid = XiaomiProtocol.encodeFrame(0x80, 0x09, byteArrayOf(1, 2))

        assertNull(XiaomiProtocol.decodeFrame(ByteArray(0)))
        assertNull(XiaomiProtocol.decodeFrame(valid.copyOf(valid.size - 1)))
        assertNull(XiaomiProtocol.decodeFrame(valid + byteArrayOf(0)))

        val badHeader = valid.copyOf().also { it[0] = 0x00 }
        assertNull(XiaomiProtocol.decodeFrame(badHeader))

        val badFooter = valid.copyOf().also { it[it.size - 1] = 0x00 }
        assertNull(XiaomiProtocol.decodeFrame(badFooter))
    }

    @Test
    fun frameLengthRejectsInvalidHeaderAndTooLargePayload() {
        assertNull(XiaomiProtocol.frameLength(byteArrayOf(1, 2, 3, 4, 5, 0, 0)))
        val tooLarge = byteArrayOf(
            0xFE.toByte(), 0xDC.toByte(), 0xBA.toByte(), 0, 0, 0x7F, 0xFF.toByte()
        )
        assertNull(XiaomiProtocol.frameLength(tooLarge))
    }

    @Test
    fun parseTlvsReadsLengthPrefixedEntries() {
        val body = byteArrayOf(
            3, 0x07, 80, 75, 90,
            1, 0x09, 1
        )

        val tlvs = XiaomiProtocol.parseTlvs(body)

        assertEquals(2, tlvs.size)
        assertEquals(0x07, tlvs[0].type)
        assertArrayEquals(byteArrayOf(80, 75, 90), tlvs[0].value)
        assertEquals(0x09, tlvs[1].type)
        assertArrayEquals(byteArrayOf(1), tlvs[1].value)
    }

    @Test
    fun parseTlvsSkipsTruncatedTrailingEntry() {
        val body = byteArrayOf(
            1, 0x09, 2,
            5, 0x07, 1, 2
        )

        val tlvs = XiaomiProtocol.parseTlvs(body)

        assertEquals(1, tlvs.size)
        assertEquals(0x09, tlvs[0].type)
    }

    @Test
    fun parseTlvsHandlesEmptyAndShortBodies() {
        assertTrue(XiaomiProtocol.parseTlvs(ByteArray(0)).isEmpty())
        assertTrue(XiaomiProtocol.parseTlvs(byteArrayOf(3)).isEmpty())
    }

    @Test
    fun parseBatteryByteHandlesLevelsChargingAndUnknown() {
        val normal = XiaomiProtocol.parseBatteryByte(0x50)
        assertEquals(80, normal.level)
        assertFalse(normal.charging)
        assertTrue(normal.known)

        val charging = XiaomiProtocol.parseBatteryByte(0xD2)
        assertEquals(82, charging.level)
        assertTrue(charging.charging)
        assertTrue(charging.known)

        val unknown = XiaomiProtocol.parseBatteryByte(0xFF)
        assertEquals(0, unknown.level)
        assertFalse(unknown.charging)
        assertFalse(unknown.known)

        assertEquals(100, XiaomiProtocol.parseBatteryByte(0x7F).level)
    }

    @Test
    fun parseBatteryValueReadsLeftRightAndCase() {
        val battery = XiaomiProtocol.parseBatteryValue(
            byteArrayOf(80, 75, (0x80 or 90).toByte())
        )

        assertEquals(80, battery!!.left)
        assertEquals(75, battery.right)
        assertEquals(90, battery.case)
        assertFalse(battery.leftCharging)
        assertFalse(battery.rightCharging)
        assertTrue(battery.caseCharging)
    }

    @Test
    fun parseBatteryValueRejectsShortValues() {
        assertNull(XiaomiProtocol.parseBatteryValue(ByteArray(2)))
    }

    @Test
    fun mergeBatteryKeepsPreviousValuesForUnknownReadings() {
        val previous = BatteryInfo(
            left = 80,
            right = 70,
            case = 60,
            leftCharging = true,
            rightCharging = false,
            caseCharging = true
        )
        val parsed = BatteryInfo(left = 0, right = 65, case = 0)

        val merged = XiaomiProtocol.mergeBattery(previous, parsed)

        assertEquals(80, merged.left)
        assertEquals(65, merged.right)
        assertEquals(60, merged.case)
        assertTrue(merged.leftCharging)
        assertFalse(merged.rightCharging)
        assertTrue(merged.caseCharging)
    }

    @Test
    fun parseRunInfoExtractsBatteryAndNoiseState() {
        val data = byteArrayOf(
            3, 0x07, 80, 75, (0x80 or 90).toByte(),
            1, 0x09, 0x01
        )

        val info = XiaomiProtocol.parseRunInfo(data)

        assertNotNull(info.battery)
        assertEquals(80, info.battery!!.left)
        assertEquals(75, info.battery.right)
        assertEquals(90, info.battery.case)
        assertTrue(info.battery.caseCharging)
        assertEquals(AncMode.ANC, info.ancMode)
    }

    @Test
    fun parseRunInfoMapsAllNoiseStatesAndIgnoresUnknown() {
        assertEquals(AncMode.OFF, XiaomiProtocol.parseRunInfo(byteArrayOf(1, 0x09, 0)).ancMode)
        assertEquals(AncMode.ANC, XiaomiProtocol.parseRunInfo(byteArrayOf(1, 0x09, 1)).ancMode)
        assertEquals(
            AncMode.TRANSPARENCY,
            XiaomiProtocol.parseRunInfo(byteArrayOf(1, 0x09, 2)).ancMode
        )
        assertNull(XiaomiProtocol.parseRunInfo(byteArrayOf(1, 0x09, 9)).ancMode)
        assertNull(XiaomiProtocol.parseRunInfo(byteArrayOf(0, 0x09)).ancMode)
    }

    @Test
    fun parseTargetInfoReadsDeviceTlvs() {
        val name = "REDMI Buds 8 Lite".toByteArray()
        val data = buildList<Byte> {
            add(2)
            add(0x01)
            addAll(byteArrayOf(0x12, 0x34).toList())
            add(2)
            add(0x02)
            addAll(byteArrayOf(0x56, 0x78).toList())
            add(name.size.toByte())
            add(0x03)
            addAll(name.toList())
        }.toByteArray()

        val info = XiaomiProtocol.parseTargetInfo(data)

        assertEquals("1234", info.vendorId)
        assertEquals("5678", info.productId)
        assertEquals("REDMI Buds 8 Lite", info.name)
    }

    @Test
    fun payloadBuildersMatchProtocolLayout() {
        assertArrayEquals(byteArrayOf(0x07), XiaomiProtocol.requestPayload(7))
        assertArrayEquals(
            byteArrayOf(0x02, 0x04, 0x01),
            XiaomiProtocol.setAncPayload(2, AncMode.ANC)
        )
        assertArrayEquals(
            byteArrayOf(0x03, 0x04, 0x02),
            XiaomiProtocol.setAncPayload(3, AncMode.TRANSPARENCY)
        )
        assertArrayEquals(
            byteArrayOf(0x04, 0x04, 0x00),
            XiaomiProtocol.setAncPayload(4, AncMode.OFF)
        )

        val challenge = ByteArray(16) { it.toByte() }
        val auth = XiaomiProtocol.authPayload(9, challenge)
        assertEquals(17, auth.size)
        assertEquals(9.toByte(), auth[0])
        assertArrayEquals(challenge, auth.copyOfRange(1, 17))
    }

    @Test
    fun responseHelpersReadStatusAndData() {
        assertNull(XiaomiProtocol.responseStatus(ByteArray(0)))
        assertEquals(0, XiaomiProtocol.responseStatus(byteArrayOf(0, 5, 1, 2)))
        assertEquals(3, XiaomiProtocol.responseStatus(byteArrayOf(3, 5)))

        assertArrayEquals(
            byteArrayOf(1, 2),
            XiaomiProtocol.responseData(byteArrayOf(0, 5, 1, 2))
        )
        assertArrayEquals(ByteArray(0), XiaomiProtocol.responseData(byteArrayOf(0, 5)))
    }
}
