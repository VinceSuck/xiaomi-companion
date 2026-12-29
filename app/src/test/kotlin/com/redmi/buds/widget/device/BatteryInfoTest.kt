package com.redmi.buds.widget.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryInfoTest {

    @Test
    fun emptyBatteryIsNotValid() {
        val battery = BatteryInfo()
        assertFalse(battery.isValid)
        assertEquals("--%/--%/--%", battery.summary())
    }

    @Test
    fun summaryIncludesCaseWhenAvailable() {
        val battery = BatteryInfo(left = 80, right = 70, case = 60)
        assertTrue(battery.isValid)
        assertEquals("80%/70%/60%", battery.summary())
    }

    @Test
    fun summaryShowsChargingMarker() {
        val battery = BatteryInfo(
            left = 80,
            right = 70,
            case = 60,
            leftCharging = true,
            caseCharging = true
        )
        assertEquals("80%+/70%/60%+", battery.summary())
    }

    @Test
    fun summaryOmitsCaseWhenZero() {
        val battery = BatteryInfo(left = 80, right = 70)
        assertEquals("80%/70%", battery.summary())
    }
}
