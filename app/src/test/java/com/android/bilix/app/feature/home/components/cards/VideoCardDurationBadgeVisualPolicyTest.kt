package com.android.bilix.app.feature.home.components.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VideoCardDurationBadgeVisualPolicyTest {

    @Test
    fun `duration badge style uses background instead of text shadow`() {
        val style = resolveVideoCardDurationBadgeVisualStyle()

        assertEquals(0.54f, style.backgroundAlpha, 0.0001f)
    }

    @Test
    fun `compact duration badge keeps enough width for mm ss text`() {
        val width = resolveVideoCardDurationBadgeMinWidthDp("02:57")

        assertEquals(40f, width, 0.0001f)
    }

    @Test
    fun `extended duration badge widens for hh mm ss text`() {
        val width = resolveVideoCardDurationBadgeMinWidthDp("1:25:10")

        assertEquals(52f, width, 0.0001f)
    }

    @Test
    fun `duration badge width grows with the capped cover font scale`() {
        val width = resolveVideoCardDurationBadgeMinWidthDp("02:57", fontScale = 1.15f)

        assertEquals(46f, width, 0.0001f)
    }

    @Test
    fun `duration badge width stops growing beyond the cover font scale cap`() {
        val atCap = resolveVideoCardDurationBadgeMinWidthDp("02:57", fontScale = 1.15f)
        val beyondCap = resolveVideoCardDurationBadgeMinWidthDp("02:57", fontScale = 2f)

        assertEquals(atCap, beyondCap, 0.0001f)
    }

    @Test
    fun `extended duration badge width also follows the capped font scale`() {
        val atCap = resolveVideoCardDurationBadgeMinWidthDp("1:25:10", fontScale = 1.15f)
        val beyondCap = resolveVideoCardDurationBadgeMinWidthDp("1:25:10", fontScale = 2f)

        assertEquals(59.8f, atCap, 0.0001f)
        assertEquals(atCap, beyondCap, 0.0001f)
    }
}
