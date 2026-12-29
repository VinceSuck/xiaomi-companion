package com.redmi.buds.widget.device

/**
 * Battery information for REDMI Buds 8 Lite.
 * Contains battery levels for left earbud, right earbud, and charging case.
 */
data class BatteryInfo(
    /** Left earbud battery percentage (0-100) */
    val left: Int = 0,
    /** Right earbud battery percentage (0-100) */
    val right: Int = 0,
    /** Charging case battery percentage (0-100) */
    val case: Int = 0,
    /** Whether the charging case is currently charging */
    val caseCharging: Boolean = false
) {
    /** Returns true if any battery level is available */
    val isValid: Boolean
        get = left > 0 || right > 0 || case > 0
}

/**
 * Extension to convert from raw battery data
 */
object BatteryInfo {
    fun fromData(data: com.redmi.buds.widget.bluetooth.BatteryManager.BatteryData): BatteryInfo {
        return BatteryInfo(
            left = data.left,
            right = data.right,
            case = data.case,
            caseCharging = data.caseCharging
        )
    }
}
