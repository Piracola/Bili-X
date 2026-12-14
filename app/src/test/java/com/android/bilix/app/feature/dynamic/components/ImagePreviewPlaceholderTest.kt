package com.android.bilix.app.feature.dynamic.components

import android.content.Context
import android.graphics.Bitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import com.android.bilix.app.core.util.withBiliImageQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class ImagePreviewPlaceholderTest {
    @Test
    fun previewReadsTheSourceQualityCacheAndRetainsItsDimensions() {
        val context: Context = RuntimeEnvironment.getApplication()
        val source = "https://i0.hdslb.com/bfs/archive/preview.jpg"
        val cache = MemoryCache.Builder().maxSizeBytes(1024 * 1024L).build()
        val loader = ImageLoader.Builder(context).memoryCache(cache).build()
        try {
            for (saver in listOf(false, true)) {
                val sourceRequest = ImageRequest.Builder(context).data(source).memoryCacheKey(source).build()
                    .withBiliImageQuality(dataSaver = saver, listQuality = 40)
                val actualKey = MemoryCache.Key(source, sourceRequest.memoryCacheKeyExtras)
                val image = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).asImage()
                cache[actualKey] = MemoryCache.Value(image)
                val preview = resolveImagePreviewPlaceholder(context, loader, source, saver, 40)
                assertEquals(actualKey, preview.cacheKey)
                assertSame(image, preview.image)
                val decoded = requireNotNull(preview.image)
                assertEquals(160, decoded.width)
                assertEquals(90, decoded.height)
            }
            // 画质档位只有 {0, 40, 70, 90, 100}（core/store/ContentDisplayPreferences.kt:39 的 qualityValues）；
            // 非法档位会被 normalizeQuality（同文件 :49）归一到 0，再在 withBiliImageQuality
            // （core/util/BiliImageQualityInterceptor.kt:33-35）回落到 HIGH_QUALITY=100 ——
            // 原来的 60 与 80 撞成同一档才会命中，这里换成两个不同的合法档 40 与 70。
            assertNull(resolveImagePreviewPlaceholder(context, loader, source, false, 70).image)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun previewMatchesWidthBucketedThumbnailCacheEntry() {
        val context: Context = RuntimeEnvironment.getApplication()
        val source = "https://i0.hdslb.com/bfs/new_dyn/sample.jpg"
        val cache = MemoryCache.Builder().maxSizeBytes(1024 * 1024L).build()
        val loader = ImageLoader.Builder(context).memoryCache(cache).build()
        try {
            val bucketedRequest = ImageRequest.Builder(context).data(source).memoryCacheKey(source).build()
                .withBiliImageQuality(dataSaver = false, listQuality = 80, targetWidthPx = 400)
            val actualKey = MemoryCache.Key(source, bucketedRequest.memoryCacheKeyExtras)
            val image = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).asImage()
            cache[actualKey] = MemoryCache.Value(image)

            val previewFromExactWidth = resolveImagePreviewPlaceholder(
                context = context,
                imageLoader = loader,
                source = source,
                dataSaver = false,
                listQuality = 80,
                sourceWidthPx = 400,
            )
            val previewWithoutWidth = resolveImagePreviewPlaceholder(
                context = context,
                imageLoader = loader,
                source = source,
                dataSaver = false,
                listQuality = 80,
            )

            assertEquals(actualKey, previewFromExactWidth.cacheKey)
            assertSame(image, previewFromExactWidth.image)
            assertEquals(actualKey, previewWithoutWidth.cacheKey)
            assertSame(image, previewWithoutWidth.image)
            assertNull(resolveImagePreviewPlaceholder(context, loader, source, true, 80).image)
        } finally {
            loader.shutdown()
        }
    }
}
