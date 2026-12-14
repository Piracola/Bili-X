package com.android.bilix.app.feature.video.ui.components

import com.android.bilix.app.core.ui.resolveMatchedLiquidIndicatorGeometry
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
            5,
            resolveCommentSortDockViewportOverflowDp(
                containerHeightDp = spec.heightDp,
                indicatorHeightDp = spec.indicatorHeightDp,
            )
        )

        val geometry = resolveMatchedLiquidIndicatorGeometry(
            dockHeightDp = spec.heightDp.toFloat(),
            indicatorHeightDp = spec.indicatorHeightDp.toFloat(),
        )
        assertEquals(48.75f, geometry.pressedHeightDp, 0.0001f)
        assertEquals(1.625f, geometry.pressedScale, 0.0001f)
        assertEquals(
            8.75f,
            geometry.pressedHeightDp - spec.heightDp.toFloat(),
            0.0001f,
        )
        assertTrue(geometry.pressedHeightDp > spec.heightDp)
    }
}
