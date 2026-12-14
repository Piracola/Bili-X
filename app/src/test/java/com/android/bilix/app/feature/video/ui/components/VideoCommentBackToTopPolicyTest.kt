package com.android.bilix.app.feature.video.ui.components

import com.android.bilix.app.core.util.shouldShowScrollToTop
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoCommentBackToTopPolicyTest {

    @Test
    fun `back to top button stays hidden near comment list top`() {
        assertFalse(
            shouldShowScrollToTop(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0
            )
        )
        assertFalse(
            shouldShowScrollToTop(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 240
            )
        )
    }

    @Test
    fun `back to top button appears after meaningful comment scroll`() {
        assertTrue(
            shouldShowScrollToTop(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 720
            )
        )
        assertTrue(
            shouldShowScrollToTop(
                firstVisibleItemIndex = 2,
                firstVisibleItemScrollOffset = 0
            )
        )
    }
}
