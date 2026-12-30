package io.github.vincesuck.xiaomicompanion.device

/**
 * Battery information for REDMI Buds 8 Lite.
 * Contains battery levels for the left earbud, right earbud and charging case.
 */
data class BatteryInfo(
    /** Left earbud battery percentage (0-100). */
    val left: Int = 0,
    /** Right earbud battery percentage (0-100). */
    val right: Int = 0,
    /** Charging case battery percentage (0-100). */
    val case: Int = 0,
    /** Whether the left earbud is charging. */
    val leftCharging: Boolean = false,
    /** Whether the right earbud is charging. */
    val rightCharging: Boolean = false,
    /** Whether the charging case is charging. */
    val caseCharging: Boolean = false
) {
    /** True when at least one battery level is available. */
    val isValid: Boolean
        get() = left > 0 || right > 0 || case > 0

    /**
     * Compact human-readable summary, e.g. `80%/75%/90%` or `80%/75%`
     * when no case reading is available.
     */
    fun summary(): String {
        if (!isValid) return "--%/--%/--%"
        return if (case > 0) {
            "${formatLevel(left, leftCharging)}/${formatLevel(right, rightCharging)}/" +
                formatLevel(case, caseCharging)
        } else {
            "${formatLevel(left, leftCharging)}/${formatLevel(right, rightCharging)}"
        }
    }

    /**
     * Single representative battery percentage for compact displays such as
     * the home-screen widget: the lowest positive reading among left, right
     * and case. Returns `null` when no reading is available.
     */
    fun primaryPercentage(): Int? {
        val levels = listOf(left, right, case).filter { it > 0 }
        return levels.minOrNull()
    }

    /** Compact display string for the widget, e.g. `80%` or `--%`. */
    fun primaryText(): String = primaryPercentage()?.let { "$it%" } ?: "--%"

    private fun formatLevel(level: Int, charging: Boolean = false): String =
        if (charging) "$level%+" else "$level%"
}
