package com.android.bilix.app.feature.dynamic.components

import com.android.bilix.app.data.model.response.DrawMajor
import com.android.bilix.app.data.model.response.DrawItem
import com.android.bilix.app.data.model.response.OpusMajor
import com.android.bilix.app.data.model.response.OpusPic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ForwardedContentPreviewPolicyTest {

    @Test
    fun resolveForwardedDrawPreviewState_returnsAllImagesWithClickedIndex() {
        val draw = DrawMajor(
            items = listOf(
                DrawItem(src = "a.jpg"),
                DrawItem(src = "b.jpg"),
                DrawItem(src = "c.jpg")
            )
        )

        val state = resolveForwardedDrawPreviewState(draw, clickedIndex = 1)

        assertEquals(listOf("a.jpg", "b.jpg", "c.jpg"), state?.images)
        assertEquals(1, state?.initialIndex)
    }

    @Test
    fun resolveForwardedOpusPreviewState_returnsNullWhenIndexInvalid() {
        val opus = OpusMajor(
            pics = listOf(
                OpusPic(url = "1.jpg"),
                OpusPic(url = "2.jpg")
            )
        )

        val state = resolveForwardedOpusPreviewState(opus, clickedIndex = 2)

        assertNull(state)
    }

    @Test
    fun resolveForwardedDrawPreviewState_keepsNineImageCollageIndexes() {
        val draw = DrawMajor(
            items = (1..9).map { DrawItem(src = "$it.jpg") }
        )

        val state = resolveForwardedDrawPreviewState(draw, clickedIndex = 8)

        assertEquals((1..9).map { "$it.jpg" }, state?.images)
        assertEquals(8, state?.initialIndex)
        assertEquals(
            DYNAMIC_FEED_PREVIEW_MAX_IMAGES,
            resolveDrawGridDisplayCount(
                totalImages = draw.items.size,
                maxDisplayImages = resolveDynamicOpusPreviewImageLimit(isDetail = false)
            )
        )
        assertEquals(3, resolveDrawGridColumnCount(displayCount = DYNAMIC_FEED_PREVIEW_MAX_IMAGES))
    }
}
