package com.android.bilix.app.feature.video.screen

import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.IntSize

/** 入场起点使用进入前的窗口坐标，系统栏变化不会重新定位起点。 */
internal fun resolvePortraitPagerEntryBounds(
    sourceInWindow: Rect?,
    viewportOriginInWindow: Offset,
    viewportSize: IntSize,
    progress: Float,
): Rect {
    val target = Rect(0f, 0f, viewportSize.width.toFloat(), viewportSize.height.toFloat())
    if (sourceInWindow == null || sourceInWindow.width <= 0f || sourceInWindow.height <= 0f) return target
    return lerp(sourceInWindow.translate(-viewportOriginInWindow), target, progress.coerceIn(0f, 1f))
}
