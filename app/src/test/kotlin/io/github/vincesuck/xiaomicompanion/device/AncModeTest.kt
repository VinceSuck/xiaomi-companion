package io.github.vincesuck.xiaomicompanion.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AncModeTest {

    @Test
    fun nextCyclesThroughAllModes() {
        assertEquals(AncMode.ANC, AncMode.OFF.next)
        assertEquals(AncMode.TRANSPARENCY, AncMode.ANC.next)
        assertEquals(AncMode.OFF, AncMode.TRANSPARENCY.next)
    }

    @Test
    fun protocolByteAndBackConversion() {
        AncMode.entries.forEach { mode ->
            assertEquals(mode, AncMode.fromProtocolByte(mode.protocolByte.toInt()))
        }
        assertNull(AncMode.fromProtocolByte(9))
    }

    @Test
    fun noiseStateMappingMatchesAncModes() {
        assertEquals(AncMode.OFF, AncMode.fromNoiseState(0))
        assertEquals(AncMode.ANC, AncMode.fromNoiseState(1))
        assertEquals(AncMode.TRANSPARENCY, AncMode.fromNoiseState(2))
        assertNull(AncMode.fromNoiseState(3))
    }
}
