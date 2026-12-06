package com.android.bilix.app.feature.video.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.android.bilix.app.core.ui.LocalComponentMotionEnabled
import com.android.bilix.app.core.ui.motion.emphasizedEnterTween
import com.android.bilix.app.core.ui.motion.rememberSystemReduceMotion
import kotlin.math.roundToInt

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
