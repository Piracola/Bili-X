package com.android.bilix.app.feature.video.screen

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.test.assertIs

class CommentUrlPolicyTest {
    @Test
    fun `host owns nonblank links before parsing or opening external apps`() {
        val calls = mutableListOf<String>()
        val open = commentUrlHandler(
            openLink = { calls.add(it) },
            openVideo = { error("video") },
            search = { error("search") },
            openSpace = { error("space") },
            openExternal = { calls.add("external") },
        )
        open("   ")
        open("  bilibili://video/BV1xx411c7mD  ")
        assertEquals(listOf("bilibili://video/BV1xx411c7mD"), calls)
    }

    @Test
    fun `missing optional routes fall back once and tolerate an unavailable browser`() {
        val calls = mutableListOf<String>()
        val open = commentUrlHandler(
            openLink = null,
            openVideo = null,
            search = { calls.add(it) },
            openSpace = { calls.add(it.toString()) },
            openExternal = {
                calls.add(it)
                error("no browser")
            },
        )
        open(" bilibili://video/BV1xx411c7mD ")
        open("bilibili://search?keyword=oppo%205g")
        open("https://space.bilibili.com/123456")
        open("https://example.com")
        assertEquals(listOf("bilibili://video/BV1xx411c7mD", "oppo 5g", "123456", "https://example.com"), calls)
    }

    @Test
    fun `bilibili hosts should open in app`() {
        assertTrue(shouldOpenCommentUrlInApp("https://www.bilibili.com/video/BV1xx411c7mD"))
        assertTrue(shouldOpenCommentUrlInApp("https://m.bilibili.com/video/BV1xx411c7mD"))
        assertTrue(shouldOpenCommentUrlInApp("https://b23.tv/abcd123"))
    }

    @Test
    fun `non bilibili hosts should not be forced in app`() {
        assertFalse(shouldOpenCommentUrlInApp("https://example.com/video/1"))
        assertFalse(shouldOpenCommentUrlInApp("mailto:demo@example.com"))
    }

    @Test
    fun `comment url target resolves videos without system intent`() {
        val target = resolveCommentUrlNavigationTarget("bilibili://video/BV1xx411c7mD")

        assertIs<CommentUrlNavigationTarget.Video>(target)
        assertEquals("BV1xx411c7mD", target.videoId)
    }

    @Test
    fun `comment url target resolves search highlights without system intent`() {
        val target = resolveCommentUrlNavigationTarget("bilibili://search?keyword=oppo%205g")

        assertIs<CommentUrlNavigationTarget.Search>(target)
        assertEquals("oppo 5g", target.keyword)
    }

    @Test
    fun `comment url target resolves user spaces without system intent`() {
        val target = resolveCommentUrlNavigationTarget("https://space.bilibili.com/123456")

        assertIs<CommentUrlNavigationTarget.Space>(target)
        assertEquals(123456L, target.mid)
    }
}
