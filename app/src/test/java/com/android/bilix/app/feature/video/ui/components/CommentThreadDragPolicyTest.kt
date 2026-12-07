package com.android.bilix.app.feature.video.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommentThreadDragPolicyTest {
    @Test
    fun `list bottom overscroll does not drag the comment thread`() {
        assertFalse(shouldStartCommentThreadDragFromList(-40f))
        assertFalse(shouldStartCommentThreadDragFromList(0f))
        assertTrue(shouldStartCommentThreadDragFromList(40f))
    }

    @Test
    fun `up and down require the same dismissal distance`() {
        assertFalse(shouldDismissCommentThreadByDrag(100f, 1000f))
        assertFalse(shouldDismissCommentThreadByDrag(-100f, 1000f))
        assertTrue(shouldDismissCommentThreadByDrag(230f, 1000f))
        assertTrue(shouldDismissCommentThreadByDrag(-230f, 1000f))
        assertFalse(shouldDismissCommentThreadByDrag(230f, 0f))
    }

    @Test
    fun `reversing a drag stops at rest and gives remaining scroll back to list`() {
        assertEquals(-20f, consumeCommentThreadReverseDrag(50f, -20f))
        assertEquals(-50f, consumeCommentThreadReverseDrag(50f, -80f))
        assertEquals(50f, consumeCommentThreadReverseDrag(-50f, 80f))
        assertEquals(0f, consumeCommentThreadReverseDrag(0f, -80f))
        assertEquals(0f, consumeCommentThreadReverseDrag(50f, 20f))
    }
}
