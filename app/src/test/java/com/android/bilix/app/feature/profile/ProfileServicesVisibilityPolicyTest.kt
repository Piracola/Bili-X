package com.android.bilix.app.feature.profile

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileServicesVisibilityPolicyTest {

    @Test
    fun `skin profile background follows phone and split layout aspect`() {
        assertEquals(
            "/skin/wide.jpg",
            resolveProfileSkinBackgroundImagePath(
                useSplitLayout = false,
                wideImagePath = "/skin/wide.jpg",
                squaredImagePath = "/skin/square.jpg",
            )
        )
        assertEquals(
            "/skin/square.jpg",
            resolveProfileSkinBackgroundImagePath(
                useSplitLayout = true,
                wideImagePath = "/skin/wide.jpg",
                squaredImagePath = "/skin/square.jpg",
            )
        )
        assertEquals(
            "/skin/square.jpg",
            resolveProfileSkinBackgroundImagePath(
                useSplitLayout = false,
                wideImagePath = " ",
                squaredImagePath = "/skin/square.jpg",
            )
        )
        assertNull(resolveProfileSkinBackgroundImagePath(false, null, ""))

    }

    @Test
    fun `history service hides when history is already visible in bottom bar`() {
        assertFalse(
            shouldShowProfileHistoryService(
                bottomBarVisibleTabIds = listOf("HOME", "DYNAMIC", "HISTORY", "PROFILE")
            )
        )
    }

    @Test
    fun `history service stays visible when history is not in bottom bar`() {
        assertTrue(
            shouldShowProfileHistoryService(
                bottomBarVisibleTabIds = listOf("HOME", "DYNAMIC", "PROFILE")
            )
        )
    }
}
