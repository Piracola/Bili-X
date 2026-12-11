package com.android.bilix.app.feature.home.components

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScrollCompactNavigationPolicyTest {
    @Test
    fun expandedDockDoesNotClipTheOriginalPressAndDragOverflow() {
        assertFalse(shouldClipScrollCompactNavigation(0f))
        assertFalse(shouldClipScrollCompactNavigation(-0.02f))
        assertTrue(shouldClipScrollCompactNavigation(0.5f))
        assertTrue(shouldClipScrollCompactNavigation(1f))
    }

    @Test
    fun searchMergeKeepsOriginalDockOwnership() {
        assertTrue(shouldUseScrollCompactNavigation(enabled = true, searchMergeEnabled = false))
        assertFalse(shouldUseScrollCompactNavigation(enabled = true, searchMergeEnabled = true))
        assertFalse(shouldUseScrollCompactNavigation(enabled = false, searchMergeEnabled = false))
    }

    @Test
    fun directionThresholdIgnoresJitterAndReversesOnFullUpwardTravel() {
        var distance = 0f
        repeat(5) { distance = accumulateDockScroll(distance, 4f) }
        assertNull(resolveScrollCompactIntent(distance, 24f))
        distance = accumulateDockScroll(distance, 4f)
        assertEquals(true, resolveScrollCompactIntent(distance, 24f))
        distance = accumulateDockScroll(distance, -3f)
        assertNull(resolveScrollCompactIntent(distance, 24f))
        distance = accumulateDockScroll(distance, -21f)
        assertEquals(false, resolveScrollCompactIntent(distance, 24f))
    }

    @Test
    fun compactEndpointIsCircularAtAllWindowWidths() {
        for (width in listOf(120, 240, 360, 520)) {
            val button = 56
            assertEquals(width, resolveScrollCompactExtent(width, button, 0f))
            assertEquals(button, resolveScrollCompactExtent(width, button, 1f))
            assertEquals(button, resolveScrollCompactExtent(64, button, 1f))
            var previous = width
            repeat(101) { step ->
                val extent = resolveScrollCompactExtent(width, button, step / 100f)
                assertTrue(extent in button..previous)
                previous = extent
            }
        }
    }
}
