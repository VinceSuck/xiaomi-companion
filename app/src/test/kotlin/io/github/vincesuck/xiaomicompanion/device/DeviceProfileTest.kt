package io.github.vincesuck.xiaomicompanion.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProfileTest {

    @Test
    fun matchesKnownModelsCaseInsensitively() {
        assertEquals("Redmi Buds 8 Pro", DeviceProfiles.match("REDMI Buds 8 Pro").model)
        assertEquals("Redmi Buds 8 Active", DeviceProfiles.match("redmi buds 8 active").model)
        assertEquals("Redmi Buds 8 Lite", DeviceProfiles.match("REDMI Buds 8 Lite").model)
        assertEquals("Redmi Buds 6 Active", DeviceProfiles.match("REDMI Buds 6 Active").model)
    }

    @Test
    fun longerModelNamesWin() {
        assertEquals("Redmi Buds 8 Pro", DeviceProfiles.match("REDMI Buds 8 Pro").model)
        assertEquals("Redmi Buds 6 Active", DeviceProfiles.match("REDMI Buds 6 Active").model)
        assertEquals("Redmi Buds 6 Play", DeviceProfiles.match("REDMI Buds 6 Play").model)
    }

    @Test
    fun unknownDevicesUseConservativeGenericProfile() {
        val profile = DeviceProfiles.match("WH-1000XM4")
        assertEquals(DeviceProfiles.generic, profile)
        assertTrue(profile.features.anc)
        assertTrue(profile.features.gestures)
        assertFalse(profile.features.equalizer)
        assertFalse(profile.features.dualConnection)
        assertFalse(profile.features.adaptiveAnc)
    }

    @Test
    fun liteProfileMatchesDocumentedCapabilities() {
        val features = DeviceProfiles.match("REDMI Buds 8 Lite").features
        assertTrue(features.anc)
        assertTrue(features.transparency)
        assertTrue(features.equalizer)
        assertFalse(features.earDetection)
        assertFalse(features.dualConnection)
    }

    @Test
    fun gestureBindingsUpdateOnlyTheRequestedSide() {
        val initial = GestureBindings(singleLeft = 1, singleRight = 2)
        val updated = initial
            .with(GestureType.SINGLE, leftSide = true, action = 3)
            .with(GestureType.LONG, leftSide = false, action = GestureActions.NOISE_CONTROL)
        assertEquals(3, updated.left(GestureType.SINGLE))
        assertEquals(2, updated.right(GestureType.SINGLE))
        assertEquals(GestureActions.UNSET, updated.left(GestureType.LONG))
        assertEquals(GestureActions.NOISE_CONTROL, updated.right(GestureType.LONG))
    }

    @Test
    fun eqLabelsFallBackForUnknownPresetCodes() {
        assertEquals("Balanced", EqPresets.label(EqPresets.BALANCED))
        assertEquals("Preset 0x7F", EqPresets.label(0x7F))
    }

    @Test
    fun noAncModelsAreExplicitlyMarked() {
        // Official Xiaomi FAQs state these models have no ANC hardware.
        for (model in listOf("REDMI Buds 4 Active", "REDMI Buds 6 Active", "REDMI Buds 8 Active", "REDMI Buds 6 Play", "REDMI Buds 4 Lite", "REDMI Buds 3 Lite", "POCO Pods")) {
            val features = DeviceProfiles.match(model).features
            assertFalse("$model must not claim ANC", features.anc)
            assertFalse("$model must not claim transparency", features.transparency)
        }
    }

    @Test
    fun ancModelsAndNewProfilesMatch() {
        assertEquals("Redmi Buds 6 Pro", DeviceProfiles.match("REDMI Buds 6 Pro").model)
        assertEquals("Redmi Buds 8", DeviceProfiles.match("REDMI Buds 8").model)
        assertEquals("Xiaomi Buds 5 Pro", DeviceProfiles.match("Xiaomi Buds 5 Pro").model)
        assertEquals("Xiaomi Buds 6", DeviceProfiles.match("Xiaomi Buds 6").model)
        assertTrue(DeviceProfiles.match("REDMI Buds 6 Pro").features.dualConnection)
        assertTrue(DeviceProfiles.match("REDMI Buds 6 Pro").features.customEq)
        val buds6Lite = DeviceProfiles.match("REDMI Buds 6 Lite").features
        assertTrue(buds6Lite.anc)
        assertTrue(buds6Lite.customEq)
        assertEquals(0, buds6Lite.eqPresets.first().code)
        assertTrue(DeviceProfiles.match("REDMI Buds 6 Play").features.lowLatency)
        assertFalse(DeviceProfiles.match("REDMI Buds 6 Play").features.customEq)
    }

    @Test
    fun buds8ProfilesUseFamilyEqPresets() {
        val eightLite = DeviceProfiles.match("REDMI Buds 8 Lite").features
        assertEquals(EqPresets.BALANCED, eightLite.eqPresets.first().code)
        assertEquals("Balanced", EqPresets.label(EqPresets.BALANCED))
        assertEquals("Balanced", EqPresets.label(EqPresets.BALANCED_STANDARD))
    }
}
