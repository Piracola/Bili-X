package com.android.bilix.app.core.util

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowSizeUtilsTest {

    @Test
    fun `material adaptive V2 size class maps all app breakpoints`() {
        val compact = androidx.window.core.layout.WindowSizeClass(599, 479)
        val medium = androidx.window.core.layout.WindowSizeClass(600, 480)
        val expanded = androidx.window.core.layout.WindowSizeClass(840, 900)
        val large = androidx.window.core.layout.WindowSizeClass(1200, 900)
        val extraLarge = androidx.window.core.layout.WindowSizeClass(1600, 900)

        assertEquals(WindowWidthSizeClass.Compact, resolveWindowWidthSizeClass(compact))
        assertEquals(WindowHeightSizeClass.Compact, resolveWindowHeightSizeClass(compact))
        assertEquals(WindowWidthSizeClass.Medium, resolveWindowWidthSizeClass(medium))
        assertEquals(WindowHeightSizeClass.Medium, resolveWindowHeightSizeClass(medium))
        assertEquals(WindowWidthSizeClass.Expanded, resolveWindowWidthSizeClass(expanded))
        assertEquals(WindowWidthSizeClass.Large, resolveWindowWidthSizeClass(large))
        assertEquals(WindowWidthSizeClass.ExtraLarge, resolveWindowWidthSizeClass(extraLarge))
        assertEquals(WindowHeightSizeClass.Expanded, resolveWindowHeightSizeClass(extraLarge))
    }

    @Test
    fun `responsive text scaling keeps unspecified units`() {
        val scaled = TextUnit.Unspecified.scaledIfSpecified(1.2f)

        assertTrue(scaled.isUnspecified)
    }

    @Test
    fun `responsive text scaling scales specified units`() {
        val scaled = 14.sp.scaledIfSpecified(1.2f)

        assertEquals(16.8f, scaled.value, 0.0001f)
    }

    @Test
    fun `stable device width ignores UI density multiplier`() {
        val scaledWindowWidth = (600 / 1.08f).dp

        assertEquals(
            WindowWidthSizeClass.Compact,
            resolveWindowWidthSizeClass(scaledWindowWidth)
        )
        assertEquals(
            WindowWidthSizeClass.Medium,
            resolveStableDeviceWidthSizeClass(600)
        )
    }

    @Test
    fun `window size class separates current window from device shape`() {
        val windowSizeClass = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 555.dp,
            heightDp = 800.dp,
            deviceWidthSizeClass = WindowWidthSizeClass.Medium
        )

        assertFalse(windowSizeClass.isTablet)
        assertFalse(windowSizeClass.isCompactDevice)
        assertTrue(windowSizeClass.isTabletDevice)
    }

    @Test
    fun `narrow current window on tablet device is recognized as foldable cover screen`() {
        val cover = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Medium,
            heightSizeClass = WindowHeightSizeClass.Compact,
            widthDp = 672.dp,
            heightDp = 459.dp,
            deviceWidthSizeClass = WindowWidthSizeClass.Large,
        )

        assertTrue(cover.isFoldableCoverScreen)
    }

    @Test
    fun `tablet-sized current window is not recognized as foldable cover screen`() {
        val inner = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 940.dp,
            heightDp = 665.dp,
            deviceWidthSizeClass = WindowWidthSizeClass.Large,
        )

        assertFalse(inner.isFoldableCoverScreen)
    }
}
