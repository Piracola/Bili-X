package com.android.bilix.app.core.ui.transition

import android.os.Build
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

internal class NavigationBlurBlendLayerCache(
    private val graphicsContext: GraphicsContext,
) {
    private var sourceLayer: GraphicsLayer? = null
    private var blurredLayer: GraphicsLayer? = null
    private var recordedBlurredSize: Size? = null

    fun prepare(frame: NavigationBlurBlendFrame, sdkInt: Int): Boolean {
        if (sdkInt < Build.VERSION_CODES.S ||
            !frame.alpha.isFinite() || frame.alpha <= 0f ||
            !frame.radiusPx.isFinite() || frame.radiusPx <= 0.01f
        ) {
            return false
        }
        sourceLayer = sourceLayer ?: graphicsContext.createGraphicsLayer()
        blurredLayer = blurredLayer ?: graphicsContext.createGraphicsLayer()
        return true
    }

    fun source(): GraphicsLayer = checkNotNull(sourceLayer)

    fun blurred(): GraphicsLayer = checkNotNull(blurredLayer)

    fun hasRecordedBlurredContent(size: Size): Boolean = recordedBlurredSize == size

    fun markBlurredContentRecorded(size: Size) {
        recordedBlurredSize = size
    }

    fun clearRecordedContent(density: Density, layoutDirection: LayoutDirection): Boolean {
        if (recordedBlurredSize == null) return false
        blurredLayer?.let { layer ->
            layer.renderEffect = null
            layer.record(density, layoutDirection, IntSize(1, 1)) {}
        }
        sourceLayer?.record(density, layoutDirection, IntSize(1, 1)) {}
        recordedBlurredSize = null
        return true
    }

    fun release() {
        val source = sourceLayer
        val blurred = blurredLayer
        sourceLayer = null
        blurredLayer = null
        recordedBlurredSize = null
        source?.let(graphicsContext::releaseGraphicsLayer)
        blurred?.let(graphicsContext::releaseGraphicsLayer)
    }
}
