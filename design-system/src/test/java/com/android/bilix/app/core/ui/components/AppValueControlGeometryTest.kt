package com.android.bilix.app.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppValueControlGeometryTest {
    @Test
    fun pointerCrossesTheQuarterStepThreshold() {
        val inset = appSliderGeometry().horizontalInset.value
        val width = 200f
        val travel = width - inset * 2
        // 位置按当前几何换算成指针比例，避免断言绑死在某一版圆角/拇指直径。
        val before = resolveAppSliderPointerFraction(inset + travel * 0.24f, width, inset, true)
        val after = resolveAppSliderPointerFraction(inset + travel * 0.26f, width, inset, true)

        assertTrue(before < 0.25f)
        assertTrue(after > 0.25f)
    }

    // 滑块几何折叠成单值，不再按 uiStyle 循环。
    @Test
    fun rtlMirrorsPointerValuesAndClampsToVisibleEndpoints() {
        val inset = appSliderGeometry().horizontalInset.value
        for (position in listOf(-10f, 0f, 52f, 200f, 210f)) {
            val ltr = resolveAppSliderPointerFraction(position, 200f, inset, true)
            val rtl = resolveAppSliderPointerFraction(position, 200f, inset, false)
            assertEquals(1f, ltr + rtl, 0.0001f)
        }
        assertEquals(0f, resolveAppSliderPointerFraction(-10f, 200f, inset, true))
        assertEquals(1f, resolveAppSliderPointerFraction(210f, 200f, inset, true))
    }

    @Test
    fun collapsedTrackKeepsAValidStartValueInBothDirections() {
        assertEquals(0f, resolveAppSliderPointerFraction(2f, 4f, 2f, true))
        assertEquals(0f, resolveAppSliderPointerFraction(2f, 4f, 2f, false))
    }
}
