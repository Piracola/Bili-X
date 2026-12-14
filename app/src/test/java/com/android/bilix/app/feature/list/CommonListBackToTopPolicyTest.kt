package com.android.bilix.app.feature.list

import com.android.bilix.app.core.util.shouldShowScrollToTop
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommonListBackToTopPolicyTest {

    @Test
    fun farFromTop_showsBackToTopButton() {
        assertTrue(
            shouldShowScrollToTop(
                firstVisibleItemIndex = 3,
                firstVisibleItemScrollOffset = 0
            )
        )
    }

    @Test
    fun topWithSmallOffset_hidesBackToTopButton() {
        assertFalse(
            shouldShowScrollToTop(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 120
            )
        )
    }
}
