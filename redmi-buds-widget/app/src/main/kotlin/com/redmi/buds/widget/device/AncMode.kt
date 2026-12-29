package com.redmi.buds.widget.device

/**
 * Noise control mode for REDMI Buds 8 Lite.
 */
enum class AncMode {
    /** Noise control is turned off */
    OFF,
    /** Active Noise Cancellation is enabled */
    ANC,
    /** Transparency mode is enabled */
    TRANSPARENCY
}

/**
 * Converts AncMode to a human-readable string */
object AncMode {
    fun toString(mode: AncMode): String {
        return when (mode) {
            AncMode.OFF -> "Off"
            AncMode.ANC -> "ANC"
            AncMode.TRANSPARENCY -> "Transparency"
        }
    }

    /** Returns the icon resource name for the mode */
    fun getIconResName(mode: AncMode): String {
        return when (mode) {
            AncMode.OFF -> "ic_anc_off"
            AncMode.ANC -> "ic_anc_on"
            AncMode.TRANSPARENCY -> "ic_anc_transparency"
        }
    }
}
