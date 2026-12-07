package com.android.bilix.app.feature.home.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BottomBarDynamicReminderBadgePolicyTest {

    @Test
    fun `only dynamic tab shows reminder badge`() {
        assertTrue(shouldShowBottomBarDynamicReminderBadge(BottomNavItem.DYNAMIC, unreadCount = 180))
        assertFalse(shouldShowBottomBarDynamicReminderBadge(BottomNavItem.DYNAMIC, unreadCount = 0))
        assertFalse(shouldShowBottomBarDynamicReminderBadge(null, unreadCount = 180))

        BottomNavItem.values()
            .filterNot { it == BottomNavItem.DYNAMIC }
            .forEach { item ->
                assertFalse(
                    shouldShowBottomBarDynamicReminderBadge(item, unreadCount = 180),
                    "${item.name} should not show the dynamic reminder badge"
                )
            }
    }

    @Test
    fun `dynamic reminder badge formats concrete unread count`() {
        assertEquals(null, formatBottomBarDynamicReminderBadge(0))
        assertEquals("1", formatBottomBarDynamicReminderBadge(1))
        assertEquals("99", formatBottomBarDynamicReminderBadge(99))
        assertEquals("99+", formatBottomBarDynamicReminderBadge(100))
        assertEquals("•", formatBottomBarDynamicReminderBadge(BOTTOM_BAR_DYNAMIC_BADGE_DOT))
        assertEquals("99+", formatBottomBarDynamicReminderBadge(180))
        assertEquals("99+", formatBottomBarDynamicReminderBadge(1_000))
    }
}
