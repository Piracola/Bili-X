package com.android.bilix.app.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.theme.AppNativeChromeTokens
import com.android.bilix.app.core.theme.CornerRadiusScale
import top.yukonga.miuix.kmp.squircle.addSquircleRect

/** Uses the same upstream path geometry as native Miuix controls. */
internal data class MiuixContainerShape(val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(Path().apply {
            addSquircleRect(size.width, size.height, with(density) { radius.toPx() })
        })
}

/**
 * 统一的形状 tokens。使用 [AppShapes.container] 而非手写 `RoundedCornerShape(N.dp)`。
 * 容器圆角只有一份语义表：Pill 级直接取 chrome tokens，其余按 [ContainerLevel] 定值，
 * 关闭液态玻璃时再切到原生连续曲率轮廓。
 */
object AppShapes {

    /** 窗口转场使用像素圆角；原生连续曲率轮廓也保留同一名义半径。 */
    fun transitionCornerRadiusPx(
        shape: Shape,
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Float = when (shape) {
        is MiuixContainerShape -> with(density) { shape.radius.toPx() }
        else -> when (val outline = shape.createOutline(size, layoutDirection, density)) {
            is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
            else -> 0f
        }
    }

    /** 导航与分类选中态共用胶囊轮廓，随实际槽位高度适配字体与窗口尺寸。 */
    val SelectionIndicator: Shape = RoundedCornerShape(percent = 50)

    fun resolveContainerCornerDp(
        level: ContainerLevel,
        liquidGlassEnabled: Boolean = true,
    ): Dp = when (level) {
        ContainerLevel.Card -> 16.dp
        ContainerLevel.MediaCover -> 12.dp
        ContainerLevel.ProminentCard -> 20.dp
        ContainerLevel.Chip -> 10.dp
        ContainerLevel.Dialog -> 32.dp
        ContainerLevel.Sheet -> if (!liquidGlassEnabled) {
            top.yukonga.miuix.kmp.layout.BottomSheetDefaults.cornerRadius
        } else {
            scaledBaseCornerDp(level)
        }
        ContainerLevel.Pill -> AppNativeChromeTokens.pillCornerRadiusDp.dp
        ContainerLevel.Micro,
        ContainerLevel.Tag,
        ContainerLevel.Field,
        ContainerLevel.Floating -> scaledBaseCornerDp(level)
    }

    private fun scaledBaseCornerDp(level: ContainerLevel): Dp =
        (AppShapeTokens.baseCornerDp(level) * CornerRadiusScale).dp

    fun resolveContainerShape(
        level: ContainerLevel,
        liquidGlassEnabled: Boolean = true,
        /** 显式半径覆盖：只给需要比档次 token 更紧轮廓的调用方（如首页信息流卡片）；null 时沿用 token。 */
        cornerRadiusOverride: Dp? = null,
    ): Shape {
        val dp = cornerRadiusOverride ?: resolveContainerCornerDp(level, liquidGlassEnabled)
        return when {
            level == ContainerLevel.Sheet -> topRounded(dp)
            !liquidGlassEnabled -> MiuixContainerShape(dp)
            else -> RoundedCornerShape(dp)
        }
    }

    /** Fill, clipping and border must share the same silhouette. */
    fun resolveBorderedContainerShape(
        level: ContainerLevel,
        liquidGlassEnabled: Boolean = true,
    ): Shape = resolveContainerShape(level, liquidGlassEnabled)

    /** Top corners only (sheet / stacked cover plate). Bottom stays square. */
    fun topRounded(radius: Dp): Shape =
        RoundedCornerShape(topStart = radius, topEnd = radius)

    /** Bottom corners only (stacked info plate under cover). Top stays square. */
    fun bottomRounded(radius: Dp): Shape =
        RoundedCornerShape(bottomStart = radius, bottomEnd = radius)

    /** Leading vertical edge rounded (e.g. mini-player stashed on the right). */
    fun startRounded(radius: Dp): Shape =
        RoundedCornerShape(topStart = radius, bottomStart = radius)

    /** Trailing vertical edge rounded (e.g. mini-player stashed on the left). */
    fun endRounded(radius: Dp): Shape =
        RoundedCornerShape(topEnd = radius, bottomEnd = radius)

    /** Single-corner badge (duration chip on cover). */
    fun topStartRounded(radius: Dp): Shape =
        RoundedCornerShape(topStart = radius)

    /** Diagonal corners (resize grip on mini-player). */
    fun diagonalTopStartBottomEnd(topStart: Dp, bottomEnd: Dp): Shape =
        RoundedCornerShape(topStart = topStart, bottomEnd = bottomEnd)

    /**
     * Chat / message bubble: large outer corners, small tail corner on the
     * near side of the speaker.
     */
    fun messageBubble(
        isOutgoing: Boolean,
        large: Dp,
        small: Dp,
    ): Shape = if (isOutgoing) {
        RoundedCornerShape(
            topStart = large,
            topEnd = large,
            bottomStart = large,
            bottomEnd = small,
        )
    } else {
        RoundedCornerShape(
            topStart = large,
            topEnd = large,
            bottomStart = small,
            bottomEnd = large,
        )
    }

    @Composable
    fun container(level: ContainerLevel, cornerRadiusOverride: Dp? = null): Shape = resolveContainerShape(
        level = level,
        liquidGlassEnabled = LocalAppThemeConfig.current.liquidGlassEnabled,
        cornerRadiusOverride = cornerRadiusOverride,
    )

    @Composable
    fun borderedContainer(level: ContainerLevel): Shape = resolveBorderedContainerShape(
        level = level,
        liquidGlassEnabled = LocalAppThemeConfig.current.liquidGlassEnabled,
    )

    @Composable
    fun containerCornerDp(level: ContainerLevel): Dp = resolveContainerCornerDp(
        level = level,
        liquidGlassEnabled = LocalAppThemeConfig.current.liquidGlassEnabled,
    )

    /** 媒体封面统一使用 12dp 的 media role。 */
    @Composable
    fun mediaCover(): Shape = container(ContainerLevel.MediaCover)

    @Composable
    fun borderedMediaCover(): Shape = borderedContainer(ContainerLevel.MediaCover)

    @Composable
    fun mediaCoverCornerDp(): Dp = containerCornerDp(ContainerLevel.MediaCover)

    /** Scale a semantic radius (e.g. long-press hint size multiplier). */
    @Composable
    fun scaledContainer(level: ContainerLevel, scale: Float): Shape {
        val base = containerCornerDp(level)
        return RoundedCornerShape(base * scale.coerceAtLeast(0.1f))
    }

    @Composable
    fun messageBubble(isOutgoing: Boolean): Shape = messageBubble(
        isOutgoing = isOutgoing,
        large = containerCornerDp(ContainerLevel.Card),
        small = containerCornerDp(ContainerLevel.Tag),
    )
}
