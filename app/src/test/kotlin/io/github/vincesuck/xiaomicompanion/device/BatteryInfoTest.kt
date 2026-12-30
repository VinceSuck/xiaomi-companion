package io.github.vincesuck.xiaomicompanion.device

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

    @Test
    fun primaryPercentageUsesLowestPositiveLevel() {
        assertEquals(60, BatteryInfo(left = 80, right = 70, case = 60).primaryPercentage())
        assertEquals(70, BatteryInfo(left = 80, right = 70).primaryPercentage())
        assertEquals(45, BatteryInfo(left = 0, right = 45, case = 90).primaryPercentage())
    }

    @Test
    fun primaryIsNullWhenNoReadings() {
        assertEquals(null, BatteryInfo().primaryPercentage())
        assertEquals("--%", BatteryInfo().primaryText())
    }

    @Test
    fun primaryTextFormatsPercentage() {
        assertEquals("60%", BatteryInfo(left = 80, right = 70, case = 60).primaryText())
    }
}
