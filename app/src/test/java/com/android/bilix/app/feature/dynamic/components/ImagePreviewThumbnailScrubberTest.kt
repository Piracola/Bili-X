package com.android.bilix.app.feature.dynamic.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ImagePreviewThumbnailScrubberTest {
    @Test
    fun resolvesDirectHitGapAndClampedEdgesFromMeasuredBounds() {
        val bounds = listOf(
            0f to 30f,
            36f to 66f,
            72f to 112f,
            118f to 148f,
        )
        assertEquals(0, resolveImagePreviewThumbnailScrubIndex(-10f, bounds, 148f, 4))
        assertEquals(0, resolveImagePreviewThumbnailScrubIndex(15f, bounds, 148f, 4))
        assertEquals(1, resolveImagePreviewThumbnailScrubIndex(50f, bounds, 148f, 4))
        // 70f 落在第 2、3 张之间的空隙：生产按最近中心兜底，第 2 张中心 51f 比第 3 张中心 92f 更近。
        assertEquals(1, resolveImagePreviewThumbnailScrubIndex(70f, bounds, 148f, 4))
        // 33f 正好落在第 1、2 张的中点（中心 15f 与 51f 距离都是 18f）：生产用严格小于比较，同距取靠前的那张。
        assertEquals(0, resolveImagePreviewThumbnailScrubIndex(33f, bounds, 148f, 4))
        assertEquals(3, resolveImagePreviewThumbnailScrubIndex(200f, bounds, 148f, 4))
    }

    @Test
    fun fallsBackToProportionalMappingWhenBoundsUnavailable() {
        assertEquals(0, resolveImagePreviewThumbnailScrubIndex(0f, emptyList(), 300f, 3))
        assertEquals(1, resolveImagePreviewThumbnailScrubIndex(150f, emptyList(), 300f, 3))
        assertEquals(2, resolveImagePreviewThumbnailScrubIndex(299f, emptyList(), 300f, 3))
        assertEquals(0, resolveImagePreviewThumbnailScrubIndex(50f, emptyList(), 300f, 1))
    }
}
