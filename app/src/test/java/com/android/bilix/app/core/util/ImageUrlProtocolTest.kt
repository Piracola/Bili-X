package com.android.bilix.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageUrlProtocolTest {

    @Test
    fun `protocol relative url gets https prefix`() {
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg",
            normalizeImageUrlProtocol("//i0.hdslb.com/bfs/archive/cover.jpg"),
        )
    }

    @Test
    fun `http prefix is replaced with https`() {
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg",
            normalizeImageUrlProtocol("http://i0.hdslb.com/bfs/archive/cover.jpg"),
        )
    }

    @Test
    fun `https url stays unchanged`() {
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg",
            normalizeImageUrlProtocol("https://i0.hdslb.com/bfs/archive/cover.jpg"),
        )
    }

    @Test
    fun `relative paths and plain text stay unchanged`() {
        assertEquals("/bfs/archive/cover.jpg", normalizeImageUrlProtocol("/bfs/archive/cover.jpg"))
        assertEquals("bfs/archive/cover.jpg", normalizeImageUrlProtocol("bfs/archive/cover.jpg"))
        assertEquals("not a url", normalizeImageUrlProtocol("not a url"))
    }

    @Test
    fun `empty string stays empty`() {
        assertEquals("", normalizeImageUrlProtocol(""))
    }

    @Test
    fun `file content and other schemes stay unchanged`() {
        assertEquals(
            "file:///android_asset/cover.png",
            normalizeImageUrlProtocol("file:///android_asset/cover.png"),
        )
        assertEquals(
            "content://com.android.bilix.app.provider/images/1",
            normalizeImageUrlProtocol("content://com.android.bilix.app.provider/images/1"),
        )
        assertEquals(
            "bilibili://video/BV1xx411c7mD",
            normalizeImageUrlProtocol("bilibili://video/BV1xx411c7mD"),
        )
    }

    @Test
    fun `size parameters are preserved`() {
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg@480w_300h_1c.webp",
            normalizeImageUrlProtocol("//i0.hdslb.com/bfs/archive/cover.jpg@480w_300h_1c.webp"),
        )
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg@480w_300h_1c.webp",
            normalizeImageUrlProtocol("http://i0.hdslb.com/bfs/archive/cover.jpg@480w_300h_1c.webp"),
        )
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg@480w_300h_1c.webp?sign=abc",
            normalizeImageUrlProtocol("https://i0.hdslb.com/bfs/archive/cover.jpg@480w_300h_1c.webp?sign=abc"),
        )
    }

    @Test
    fun `embedded protocol inside query stays unchanged`() {
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg?redirect=http://example.com/a",
            normalizeImageUrlProtocol("https://i0.hdslb.com/bfs/archive/cover.jpg?redirect=http://example.com/a"),
        )
    }

    @Test
    fun `uppercase protocol and whitespace boundaries stay predictable`() {
        assertEquals(
            "HTTP://i0.hdslb.com/bfs/archive/cover.jpg",
            normalizeImageUrlProtocol("HTTP://i0.hdslb.com/bfs/archive/cover.jpg"),
        )
        assertEquals(
            " http://i0.hdslb.com/bfs/archive/cover.jpg",
            normalizeImageUrlProtocol(" http://i0.hdslb.com/bfs/archive/cover.jpg"),
        )
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg ",
            normalizeImageUrlProtocol("http://i0.hdslb.com/bfs/archive/cover.jpg "),
        )
    }

    @Test
    fun `helper does not trim input`() {
        assertEquals(
            " //i0.hdslb.com/bfs/archive/cover.jpg",
            normalizeImageUrlProtocol(" //i0.hdslb.com/bfs/archive/cover.jpg"),
        )
    }
}
