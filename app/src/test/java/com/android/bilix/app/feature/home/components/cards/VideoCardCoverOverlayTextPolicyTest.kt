package com.android.bilix.app.feature.home.components.cards

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoCardCoverOverlayTextPolicyTest {

    @Test
    fun coverOverlayTextShadowIsSoftAndReadable() {
        val shadow = resolveVideoCardCoverOverlayTextShadow()
        assertTrue(shadow.blurRadius in 2.5f..4.5f)
        assertTrue(shadow.color.alpha in 0.4f..0.7f)
        assertTrue(shadow.offset.y > 0f)
    }
}
