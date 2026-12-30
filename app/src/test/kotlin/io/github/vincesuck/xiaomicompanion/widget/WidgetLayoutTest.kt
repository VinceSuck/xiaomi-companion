package io.github.vincesuck.xiaomicompanion.widget

import io.github.vincesuck.xiaomicompanion.R
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutTest {

    @Test
    fun wideShortSizesUseCompactLayout() {
        assertEquals(
            R.layout.widget_layout_2x1,
            WidgetLayouts.forSize(widthDp = 250, heightDp = 80)
        )
        assertEquals(
            R.layout.widget_layout_2x1,
            WidgetLayouts.forSize(widthDp = 160, heightDp = 110)
        )
        // A true 2x1 cell on a compact phone is ~150dp wide: height decides.
        assertEquals(
            R.layout.widget_layout_2x1,
            WidgetLayouts.forSize(widthDp = 150, heightDp = 85)
        )
    }

    @Test
    fun squareSizesUseSquareLayout() {
        assertEquals(
            R.layout.widget_layout_2x2,
            WidgetLayouts.forSize(widthDp = 180, heightDp = 180)
        )
        assertEquals(
            R.layout.widget_layout_2x2,
            WidgetLayouts.forSize(widthDp = 200, heightDp = 160)
        )
    }

    @Test
    fun largeSizesUseFullLayout() {
        assertEquals(
            R.layout.widget_layout,
            WidgetLayouts.forSize(widthDp = 320, heightDp = 160)
        )
        assertEquals(
            R.layout.widget_layout,
            WidgetLayouts.forSize(widthDp = 400, heightDp = 240)
        )
    }

    @Test
    fun unknownSizesFallBackToFullLayout() {
        assertEquals(
            R.layout.widget_layout,
            WidgetLayouts.forSize(widthDp = 0, heightDp = 0)
        )
    }
}
