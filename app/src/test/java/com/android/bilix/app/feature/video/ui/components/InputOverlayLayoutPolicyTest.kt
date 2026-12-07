package com.android.bilix.app.feature.video.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InputOverlayLayoutPolicyTest {

    @Test
    fun compactWindows_keepFullWidthInputOverlay() {
        assertEquals(390, resolveBottomInputOverlayMaxWidthDp(390))
        assertEquals(599, resolveBottomInputOverlayMaxWidthDp(599))
    }

    @Test
    fun mediumAndAboveWindows_capInputOverlayAt640Dp() {
        assertEquals(640, resolveBottomInputOverlayMaxWidthDp(600))
        assertEquals(640, resolveBottomInputOverlayMaxWidthDp(840))
        assertEquals(640, resolveBottomInputOverlayMaxWidthDp(1280))
        assertEquals(640, resolveBottomInputOverlayMaxWidthDp(1920))
    }
}
