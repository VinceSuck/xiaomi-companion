package io.github.vincesuck.xiaomicompanion.device

import androidx.annotation.DrawableRes
import io.github.vincesuck.xiaomicompanion.R

/**
 * Noise control mode for REDMI Buds 8 Lite.
 */
enum class AncMode(
    val label: String,
    val shortLabel: String,
    @DrawableRes val iconRes: Int
) {
    /** Noise control is turned off. */
    OFF("Off", "Off", R.drawable.anc_off),

    /** Active Noise Cancellation is enabled. */
    ANC("ANC", "ANC", R.drawable.anc_on),

    /** Transparency mode is enabled. */
    TRANSPARENCY("Transparency", "Trans", R.drawable.anc_transparency);

    /** Value used by the SET_TARGET_INFO command (type 4). */
    val protocolByte: Byte
        get() = when (this) {
            OFF -> 0x00
            ANC -> 0x01
            TRANSPARENCY -> 0x02
        }

    /** Next mode when cycling Off -> ANC -> Transparency -> Off. */
    val next: AncMode
        get() = when (this) {
            OFF -> ANC
            ANC -> TRANSPARENCY
            TRANSPARENCY -> OFF
        }

    companion object {
        /** Maps a SET_TARGET_INFO mode byte to a mode. */
        fun fromProtocolByte(value: Int): AncMode? = when (value and 0xFF) {
            0x00 -> OFF
            0x01 -> ANC
            0x02 -> TRANSPARENCY
            else -> null
        }

        /** Maps the device's noise-state TLV value to a mode. */
        fun fromNoiseState(value: Int): AncMode? = when (value and 0xFF) {
            0 -> OFF
            1 -> ANC
            2 -> TRANSPARENCY
            else -> null
        }
    }
}
