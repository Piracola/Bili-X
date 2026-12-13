package com.android.bilix.app.core.ui.transition

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationBlurBlendLayerCacheTest {
    @Test
    fun clearFramesDoNotAllocateLayersBeforeBlurIsNeeded() {
        val graphicsContext = mockk<GraphicsContext>()
        val layers = NavigationBlurBlendLayerCache(graphicsContext)

        assertFalse(layers.prepare(NavigationBlurBlendFrame(0f, 0f), sdkInt = 35))
        assertFalse(layers.prepare(NavigationBlurBlendFrame(8f, 1f), sdkInt = 30))
        verify(exactly = 0) { graphicsContext.createGraphicsLayer() }
    }

    @Test
    fun nonFiniteBlurFramesDoNotAllocateLayers() {
        val graphicsContext = mockk<GraphicsContext>()
        val layers = NavigationBlurBlendLayerCache(graphicsContext)

        assertFalse(layers.prepare(NavigationBlurBlendFrame(Float.NaN, 8f), sdkInt = 35))
        assertFalse(layers.prepare(NavigationBlurBlendFrame(1f, Float.NaN), sdkInt = 35))
        assertFalse(layers.prepare(NavigationBlurBlendFrame(Float.POSITIVE_INFINITY, 8f), sdkInt = 35))
        assertFalse(layers.prepare(NavigationBlurBlendFrame(1f, Float.POSITIVE_INFINITY), sdkInt = 35))
        verify(exactly = 0) { graphicsContext.createGraphicsLayer() }
    }

    @Test
    fun blurLayersAreCreatedLazilyReusedAndReleasedExactlyOnce() {
        val graphicsContext = mockk<GraphicsContext>()
        val source = mockk<GraphicsLayer>(relaxed = true)
        val blurred = mockk<GraphicsLayer>(relaxed = true)
        every { graphicsContext.createGraphicsLayer() } returnsMany listOf(source, blurred)
        every { graphicsContext.releaseGraphicsLayer(source) } returns Unit
        every { graphicsContext.releaseGraphicsLayer(blurred) } returns Unit
        val layers = NavigationBlurBlendLayerCache(graphicsContext)
        val frame = NavigationBlurBlendFrame(8f, 1f)

        assertTrue(layers.prepare(frame, sdkInt = 35))
        assertSame(source, layers.source())
        assertSame(blurred, layers.blurred())
        assertFalse(layers.prepare(NavigationBlurBlendFrame(0f, 0f), sdkInt = 35))
        assertTrue(layers.prepare(frame, sdkInt = 35))
        assertSame(source, layers.source())
        assertSame(blurred, layers.blurred())

        layers.release()
        layers.release()
        verify(exactly = 2) { graphicsContext.createGraphicsLayer() }
        verify(exactly = 1) { graphicsContext.releaseGraphicsLayer(source) }
        verify(exactly = 1) { graphicsContext.releaseGraphicsLayer(blurred) }
    }

    @Test
    fun recordedBlurLayerIsRebuiltAfterSizeChangesAndClearedWhenMotionSettles() {
        val graphicsContext = mockk<GraphicsContext>()
        val source = mockk<GraphicsLayer>(relaxed = true)
        val blurred = mockk<GraphicsLayer>(relaxed = true)
        every { graphicsContext.createGraphicsLayer() } returnsMany listOf(source, blurred)
        val layers = NavigationBlurBlendLayerCache(graphicsContext)
        val frame = NavigationBlurBlendFrame(8f, 1f)
        val size = Size(100f, 120f)

        assertTrue(layers.prepare(frame, sdkInt = 35))
        assertFalse(layers.hasRecordedBlurredContent(size))
        layers.markBlurredContentRecorded(size)
        assertTrue(layers.hasRecordedBlurredContent(size))
        assertFalse(layers.hasRecordedBlurredContent(Size(120f, 100f)))
        assertTrue(layers.clearRecordedContent(Density(1f), LayoutDirection.Ltr))
        assertFalse(layers.hasRecordedBlurredContent(size))
        assertFalse(layers.clearRecordedContent(Density(1f), LayoutDirection.Ltr))

        assertTrue(layers.prepare(frame, sdkInt = 35))
        assertFalse(layers.hasRecordedBlurredContent(size))
        layers.markBlurredContentRecorded(size)
        assertTrue(layers.hasRecordedBlurredContent(size))
    }
}
