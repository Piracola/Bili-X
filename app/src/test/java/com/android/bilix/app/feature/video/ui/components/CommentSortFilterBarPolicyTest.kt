package com.android.bilix.app.feature.video.ui.components

import com.android.bilix.app.feature.video.viewmodel.CommentSortMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommentSortFilterBarPolicyTest {

    @Test
    fun `compact glass sort slots preserve disabled material defaults`() {
        val native = resolveCommentSortSegmentedControlSpec(2, liquidGlassEnabled = false)
        val glass = resolveCommentSortSegmentedControlSpec(2, liquidGlassEnabled = true)
        assertEquals(66, native.itemWidthDp)
        assertEquals(56, glass.itemWidthDp)
        assertEquals(native.heightDp, glass.heightDp)
        assertEquals(native.indicatorHeightDp, glass.indicatorHeightDp)
        assertEquals(native, resolveCommentSortSegmentedControlSpec(2))
    }

    @Test
    fun `sort segmented control leaves room for bottom bar matched indicator scale`() {
        val spec = resolveCommentSortSegmentedControlSpec(itemCount = 2)

        assertEquals(66, spec.itemWidthDp)
        assertEquals(40, spec.heightDp)
        assertEquals(30, spec.indicatorHeightDp)
        assertTrue(
            hasCommentSortIndicatorScaleClearance(
                containerHeightDp = spec.heightDp,
                indicatorHeightDp = spec.indicatorHeightDp
            )
        )
        assertEquals(
            8,
            resolveCommentSortDockViewportOverflowDp(
                containerHeightDp = spec.heightDp,
                indicatorHeightDp = spec.indicatorHeightDp,
            )
        )
    }
}
