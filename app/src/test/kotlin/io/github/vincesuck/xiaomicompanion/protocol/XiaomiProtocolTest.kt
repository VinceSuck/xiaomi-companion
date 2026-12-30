package io.github.vincesuck.xiaomicompanion.protocol

import io.github.vincesuck.xiaomicompanion.device.AncMode
import io.github.vincesuck.xiaomicompanion.device.BatteryInfo
import io.github.vincesuck.xiaomicompanion.device.EqPresets
import io.github.vincesuck.xiaomicompanion.device.GestureType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XiaomiProtocolTest {

    private fun hex(value: String): ByteArray =
        ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }

    @Test
    fun saferPlusMatchesPublishedTestVectors() {
        val vectors = listOf(
            "9762e8a1836d32cc4b7b8605c553545f" to "f7fe2d0211bab715efe4c33ac740574d",
            "9ddc4d55a9f74b1c2df9d11a2762b281" to "ac0512878403a24c87d1b6cb974061c9",
            "a979ae189a0c36bf973de72297ed1595" to "7b09a3799fa3005472c2673c9c45e82b",
            "57990d37d3dad961ee7e6a092ba4f2ef" to "6b21b2bdd693d3147ee9e6f41e46eb87",
            "60c881a805416aeeaa3a1e079d879568" to "787748b987ecf34ab33464eaa78f44ba"
        )
        for ((challenge, expected) in vectors) {
            assertArrayEquals(
                "challenge $challenge",
                hex(expected),
                SaferPlus.computeChallengeResponse(hex(challenge))
            )
        }
    }

    @Test
    fun encodePhoneRequestMatchesProtocolLayout() {
        val frame = XiaomiProtocol.encode(
            XiaomiProtocol.encodeSetAncMode(7, AncMode.ANC)
        )

        // FE DC BA | C4 | 08 | 00 04 (seq + 3 payload) | 07 | 02 04 01 | EF
        assertArrayEquals(
            byteArrayOf(
                0xFE.toByte(), 0xDC.toByte(), 0xBA.toByte(),
                0xC4.toByte(), 0x08, 0x00, 0x04, 7,
                0x02, 0x04, 0x01, 0xEF.toByte()
            ),
            frame
        )
    }

    @Test
    fun encodeResponseIncludesZeroPadAndExtraLength() {
        val frame = XiaomiProtocol.encode(
            XiaomiProtocol.Message(XiaomiProtocol.TYPE_RESPONSE, 0x51, 3, byteArrayOf(0x01))
        )

        // FE DC BA | 04 | 51 | 00 03 (seq + pad + 1 payload) | 00 | 03 | 01 | EF
        assertArrayEquals(
            byteArrayOf(
                0xFE.toByte(), 0xDC.toByte(), 0xBA.toByte(),
                0x04, 0x51, 0x00, 0x03, 0x00, 0x03, 0x01, 0xEF.toByte()
            ),
            frame
        )
    }

    @Test
    fun decodeRoundTripsRequestAndResponse() {
        val request = XiaomiProtocol.encode(
            XiaomiProtocol.encodeStartAuthentication(1, ByteArray(16) { it.toByte() })
        )
        val decodedRequest = XiaomiProtocol.decode(request)
        assertNotNull(decodedRequest)
        assertEquals(XiaomiProtocol.TYPE_PHONE_REQUEST, decodedRequest!!.type)
        assertEquals(XiaomiProtocol.OPCODE_AUTH_CHALLENGE, decodedRequest.opcode)
        assertEquals(1, decodedRequest.sequence)
        assertEquals(17, decodedRequest.payload.size)
        assertEquals(0x01.toByte(), decodedRequest.payload[0])

        val response = XiaomiProtocol.encode(
            XiaomiProtocol.Message(XiaomiProtocol.TYPE_RESPONSE, 0x02, 9, byteArrayOf(1, 2, 3))
        )
        val decodedResponse = XiaomiProtocol.decode(response)
        assertNotNull(decodedResponse)
        assertEquals(9, decodedResponse!!.sequence)
        assertArrayEquals(byteArrayOf(1, 2, 3), decodedResponse.payload)
    }

    @Test
    fun decodeRejectsMalformedFrames() {
        val valid = XiaomiProtocol.encode(XiaomiProtocol.encodeGetDeviceInfo(2))
        assertNull(XiaomiProtocol.decode(ByteArray(0)))
        assertNull(XiaomiProtocol.decode(valid.copyOf(valid.size - 1)))
        assertNull(XiaomiProtocol.decode(valid + byteArrayOf(0)))
        assertNull(XiaomiProtocol.decode(valid.copyOf().also { it[0] = 0 }))
        assertNull(XiaomiProtocol.decode(valid.copyOf().also { it[it.size - 1] = 0 }))
    }

    @Test
    fun decoderReassemblesSplitAndPiggybackedFrames() {
        val first = XiaomiProtocol.encode(XiaomiProtocol.encodeAuthConfirm(1))
        val second = XiaomiProtocol.encode(XiaomiProtocol.encodeGetDeviceRunInfo(2))
        val decoder = XiaomiProtocol.FrameDecoder()

        // Byte at a time.
        val parsed = mutableListOf<XiaomiProtocol.Message>()
        for (byte in first + second) {
            parsed += decoder.push(byteArrayOf(byte))
        }
        assertEquals(2, parsed.size)
        assertEquals(XiaomiProtocol.OPCODE_AUTH_CONFIRM, parsed[0].opcode)
        assertEquals(XiaomiProtocol.OPCODE_GET_DEVICE_RUN_INFO, parsed[1].opcode)
        assertEquals(2, parsed[1].sequence)
    }

    @Test
    fun decoderKeepsPayloadsContainingHeaderBytesAndResyncsGarbage() {
        val frame = XiaomiProtocol.encode(
            XiaomiProtocol.Message(
                XiaomiProtocol.TYPE_EARBUDS_NOTIFY,
                0xF4,
                4,
                byteArrayOf(0xFE.toByte(), 0xDC.toByte(), 0xBA.toByte(), 0x42, 0xEF.toByte())
            )
        )
        val parsed = XiaomiProtocol.FrameDecoder().push(byteArrayOf(0x00, 0x42) + frame)

        assertEquals(1, parsed.size)
        assertEquals(4, parsed[0].sequence)
        assertArrayEquals(
            byteArrayOf(0xFE.toByte(), 0xDC.toByte(), 0xBA.toByte(), 0x42, 0xEF.toByte()),
            parsed[0].payload
        )
    }

    @Test
    fun parseTlvsUsesLengthIncludingIndexByte() {
        val body = byteArrayOf(
            4, 0x07, 80, 75, 90,
            2, 0x09, 1
        )
        val tlvs = XiaomiProtocol.parseTlvs(body)

        assertEquals(2, tlvs.size)
        assertEquals(0x07, tlvs[0].index)
        assertArrayEquals(byteArrayOf(80, 75, 90), tlvs[0].value)
        assertEquals(0x09, tlvs[1].index)
        assertArrayEquals(byteArrayOf(1), tlvs[1].value)
    }

    @Test
    fun parseBatteryByteAndValue() {
        val normal = XiaomiProtocol.parseBatteryByte(0x50)
        assertEquals(80, normal.level)
        assertFalse(normal.charging)
        assertTrue(normal.known)

        val charging = XiaomiProtocol.parseBatteryByte(0xD2)
        assertEquals(82, charging.level)
        assertTrue(charging.charging)

        val unknown = XiaomiProtocol.parseBatteryByte(0xFF)
        assertFalse(unknown.known)
        assertEquals(0, unknown.level)

        val battery = XiaomiProtocol.parseBatteryValue(
            byteArrayOf(80, 75, (0x80 or 90).toByte())
        )
        assertEquals(80, battery!!.left)
        assertEquals(75, battery.right)
        assertEquals(90, battery.case)
        assertTrue(battery.caseCharging)
        assertNull(XiaomiProtocol.parseBatteryValue(ByteArray(2)))
    }

    @Test
    fun mergeBatteryKeepsPreviousValuesForUnknownReadings() {
        val previous = BatteryInfo(
            left = 80,
            right = 70,
            case = 60,
            leftCharging = true,
            caseCharging = true
        )
        val merged = XiaomiProtocol.mergeBattery(previous, BatteryInfo(left = 0, right = 65, case = 0))

        assertEquals(80, merged.left)
        assertEquals(65, merged.right)
        assertEquals(60, merged.case)
        assertTrue(merged.leftCharging)
        assertTrue(merged.caseCharging)
    }

    @Test
    fun parseDeviceInfoReadsFirmwareVidPidAndBattery() {
        val data = byteArrayOf(
            5, 0x01, 0x30, 0x06, 0x00, 0x00,
            5, 0x03, 0x12, 0x34, 0x56, 0x78,
            4, 0x07, 80, 75, (0x80 or 90).toByte()
        )
        val result = XiaomiProtocol.parseDeviceInfo(data)

        assertEquals("3.0.0.6", result.info.firmware)
        assertEquals("1234", result.info.vendorId)
        assertEquals("5678", result.info.productId)
        assertEquals(80, result.battery!!.left)
        assertEquals(75, result.battery.right)
        assertEquals(90, result.battery.case)
        assertTrue(result.battery.caseCharging)
    }

    @Test
    fun parseRunInfoReadsNoiseModeAndWearing() {
        assertEquals(AncMode.OFF, XiaomiProtocol.parseRunInfo(byteArrayOf(2, 0x09, 0)).ancMode)
        assertEquals(AncMode.ANC, XiaomiProtocol.parseRunInfo(byteArrayOf(2, 0x09, 1)).ancMode)
        assertEquals(
            AncMode.TRANSPARENCY,
            XiaomiProtocol.parseRunInfo(byteArrayOf(2, 0x09, 2)).ancMode
        )
        assertNull(XiaomiProtocol.parseRunInfo(byteArrayOf(2, 0x09, 9)).ancMode)
        assertEquals(true, XiaomiProtocol.parseRunInfo(byteArrayOf(2, 0x0A, 0)).wearing)
        assertEquals(false, XiaomiProtocol.parseRunInfo(byteArrayOf(2, 0x0A, 1)).wearing)
    }

    @Test
    fun parseDeviceUpdateReadsBatteryAndAnc() {
        val data = byteArrayOf(
            4, 0x00, 80, 75, 90,
            2, 0x04, 2
        )
        val update = XiaomiProtocol.parseDeviceUpdate(data)

        assertEquals(80, update.battery!!.left)
        assertEquals(90, update.battery.case)
        assertEquals(AncMode.TRANSPARENCY, update.ancMode)
    }

    @Test
    fun parseNotifyConfigReadsModeAtOffsetPlusThree() {
        val notify = XiaomiProtocol.parseNotifyConfig(byteArrayOf(0x04, 0x00, 0x0B, 0x02, 0x03))
        assertEquals(AncMode.TRANSPARENCY, notify.ancMode)
        assertEquals(3, notify.strength)

        // Must not crash on malformed/truncated notify payloads.
        XiaomiProtocol.parseNotifyConfig(byteArrayOf(0x01, 0x00))
        XiaomiProtocol.parseNotifyConfig(ByteArray(0))
        assertNull(XiaomiProtocol.parseNotifyConfig(byteArrayOf(0x01, 0x00)).ancMode)
    }

    @Test
    fun commandPayloadsMatchDocumentedProtocol() {
        assertArrayEquals(
            byteArrayOf(2, 0x04, 0x01),
            XiaomiProtocol.encodeSetAncMode(9, AncMode.ANC).payload
        )
        assertArrayEquals(
            byteArrayOf(2, 0x04, 0x02),
            XiaomiProtocol.encodeSetAncMode(9, AncMode.TRANSPARENCY).payload
        )
        assertArrayEquals(
            byteArrayOf(2, 0x04, 0x00),
            XiaomiProtocol.encodeSetAncMode(9, AncMode.OFF).payload
        )
        assertArrayEquals(
            byteArrayOf(0x01, 0x00),
            XiaomiProtocol.encodeAuthConfirm(4).payload
        )
        assertArrayEquals(
            byteArrayOf(0x01),
            XiaomiProtocol.encodeAuthConfirmResponse(4).payload
        )
    }

    @Test
    fun configCommandsMatchDocumentedPayloads() {
        assertArrayEquals(
            byteArrayOf(0x00, 0x07),
            XiaomiProtocol.encodeGetConfig(3, XiaomiProtocol.CONFIG_EQ_PRESET).payload
        )
        assertArrayEquals(
            byteArrayOf(0x03, 0x00, 0x07, EqPresets.BASS.toByte()),
            XiaomiProtocol.encodeSetEqPreset(4, EqPresets.BASS).payload
        )
        assertArrayEquals(
            byteArrayOf(0x03, 0x00, 0x04, 0x01),
            XiaomiProtocol.encodeSetBooleanConfig(
                5,
                XiaomiProtocol.CONFIG_DOUBLE_CONNECTION,
                enabled = true
            ).payload
        )
        assertArrayEquals(
            byteArrayOf(0x05, 0x00, 0x02, 0x04, 0x03, 0xFF.toByte()),
            XiaomiProtocol.encodeSetGesture(
                6,
                GestureType.SINGLE,
                leftSide = true,
                action = 3
            ).payload
        )
        assertArrayEquals(
            byteArrayOf(0x05, 0x00, 0x02, 0x03, 0xFF.toByte(), 0x06),
            XiaomiProtocol.encodeSetGesture(
                7,
                GestureType.LONG,
                leftSide = false,
                action = 6
            ).payload
        )
        assertArrayEquals(
            byteArrayOf(0x02, 0x06, 0x01),
            XiaomiProtocol.encodeSetEarDetection(8, enabled = true).payload
        )
    }

    @Test
    fun parseConfigReadsEqBooleansAndStrength() {
        val eq = XiaomiProtocol.parseConfig(byteArrayOf(0x04, 0x00, 0x07, EqPresets.TREBLE.toByte()))
        assertEquals(XiaomiProtocol.CONFIG_EQ_PRESET, eq!!.configId)
        assertEquals(EqPresets.TREBLE, eq.config.eqPreset)

        val dual = XiaomiProtocol.parseConfig(byteArrayOf(0x04, 0x00, 0x04, 0x01), eq.config)
        assertEquals(true, dual!!.config.doubleConnection)
        assertEquals(EqPresets.TREBLE, dual.config.eqPreset)

        val adaptive = XiaomiProtocol.parseConfig(
            byteArrayOf(0x04, 0x00, 0x25, 0x00),
            dual.config
        )
        assertEquals(false, adaptive!!.config.adaptiveAnc)

        val earDetection = XiaomiProtocol.parseConfig(
            byteArrayOf(0x04, 0x00, 0x06, 0x01),
            adaptive.config
        )
        assertEquals(true, earDetection!!.config.earDetection)

        val strength = XiaomiProtocol.parseConfig(
            byteArrayOf(0x05, 0x00, 0x0B, 0x02, 0x03),
            earDetection.config
        )
        assertEquals(3, strength!!.config.effectStrengthTransparency)
        assertNull(XiaomiProtocol.parseConfig(byteArrayOf(0x02, 0x00, 0x07)))
        assertNull(XiaomiProtocol.parseConfig(byteArrayOf(0x04, 0x00, 0x7F, 0x01)))
    }

    @Test
    fun parseConfigMergesGestureGroupsAndKeepsPartialSlots() {
        val first = XiaomiProtocol.parseConfig(
            byteArrayOf(
                0x0F, 0x00, 0x02,
                0x04, 0x01, 0x02,
                0x01, 0x03, 0x04,
                0x02, 0x05, 0x06,
                0x03, 0x00, 0x08
            )
        )!!.config
        val gestures = first.gestures!!
        assertEquals(1, gestures.singleLeft)
        assertEquals(2, gestures.singleRight)
        assertEquals(3, gestures.doubleLeft)
        assertEquals(4, gestures.doubleRight)
        assertEquals(5, gestures.tripleLeft)
        assertEquals(6, gestures.tripleRight)
        assertEquals(0, gestures.longLeft)
        assertEquals(8, gestures.longRight)

        // Partial reply only carries the double-tap group; known slots stay.
        val partial = XiaomiProtocol.parseConfig(
            byteArrayOf(0x06, 0x00, 0x02, 0x01, 0x09, 0x0A),
            first
        )!!.config
        assertEquals(1, partial.gestures!!.singleLeft)
        assertEquals(9, partial.gestures!!.doubleLeft)
        assertEquals(10, partial.gestures!!.doubleRight)
        assertEquals(0, partial.gestures!!.longLeft)
    }
}
