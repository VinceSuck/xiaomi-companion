package io.github.vincesuck.xiaomicompanion.widget

import io.github.vincesuck.xiaomicompanion.R

/**
 * Pure size-to-layout mapping for the home-screen widget. Kept free of
 * Android-framework references (other than resource IDs) so it can be
 * unit-tested on the JVM.
 */
object WidgetLayouts {

    /**
     * Picks the layout bucket for a widget size in dp:
     * wide/short → 2x1 compact, narrow/square → 2x2, everything else
     * (4x2 and up, or unknown size) → the full layout.
     */
    fun forSize(widthDp: Int, heightDp: Int): Int = when {
        widthDp <= 0 || heightDp <= 0 -> R.layout.widget_layout
        heightDp <= 110 && widthDp >= 160 -> R.layout.widget_layout_2x1
        widthDp < 240 -> R.layout.widget_layout_2x2
        else -> R.layout.widget_layout
    }
}
