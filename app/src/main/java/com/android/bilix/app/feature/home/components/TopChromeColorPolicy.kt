package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.android.bilix.app.core.ui.AppSurfaceTokens
import androidx.compose.ui.graphics.luminance
import com.android.bilix.app.core.ui.wallpaper.WallpaperLuminanceBand
import com.android.bilix.app.core.ui.wallpaper.resolveWallpaperProtectionAlpha
import kotlin.math.max
import kotlin.math.min

/**
 * 顶栏衬底遮色：能采样页面内容时是磨砂遮色（模糊在下、遮色在上），
 * 采不到背景或低模糊预算时把底色补满不透明，正文不会从顶栏透出。
 * 首页顶栏与共用顶栏同一套取值。
 * 调用方显式传全透明底色时原样返回：Color.Transparent 补 alpha 会变成黑条。
 */
internal fun resolveTopChromeSlabSurfaceColor(
    baseColor: Color,
    blurAvailable: Boolean,
    frostedScrimAlpha: Float = AppSurfaceTokens.FrostedScrimAlpha,
): Color = when {
    baseColor.alpha <= 0f -> baseColor
    blurAvailable -> baseColor.copy(alpha = frostedScrimAlpha)
    else -> baseColor.copy(alpha = 1f)
}

/** 顶部渐隐保留背景色；仅为当前前景文字补充局部对比度保护。 */
internal fun resolveTopChromeFadeColor(
    surfaceColor: Color,
    foregroundColor: Color,
    blurred: Boolean,
    backgroundColor: Color? = null,
    readabilityBand: WallpaperLuminanceBand? = null,
): Color {
    if (surfaceColor.alpha <= 0f) return surfaceColor
    val surface = surfaceColor.copy(alpha = 1f)
    val sampled = backgroundColor?.takeIf { it.alpha > 0f }
    val tinted = sampled?.let { lerp(surface, it.copy(alpha = 1f), 0.45f) } ?: surface
    val foregroundLuminance = foregroundColor.luminance()
    fun readable(color: Color): Boolean {
        val luminance = color.luminance()
        return (max(foregroundLuminance, luminance) + 0.05f) /
            (min(foregroundLuminance, luminance) + 0.05f) >= 4.5f
    }
    // 极亮或极暗的取色不能破坏主题原有的文字对比度。
    val fill = if (readable(tinted)) tinted else {
        val fraction = minimumReadableFraction(0f) { readable(lerp(tinted, surface, it)) }
        lerp(tinted, surface, fraction)
    }
    val protection = resolveWallpaperProtectionAlpha(
        band = readabilityBand ?: WallpaperLuminanceBand(0f, 0.5f, 1f),
        surfaceColor = fill,
        foregroundColor = foregroundColor,
        blurred = blurred,
    )
    // 有模糊时让真实背景透色；单独渐隐仍保留消隐强度，但不再完全盖实。
    val minimum = if (blurred) 0.18f else 0.76f
    val base = max(minimum, protection)
    // 亮度带只是灰阶近似：极端底色按实际合成结果复核，不达标才继续补足。
    val initial = fill.copy(alpha = base * surfaceColor.alpha)
    if (sampled == null) return initial
    val background = sampled.copy(alpha = 1f)
    if (readable(initial.compositeOver(background))) return initial
    val alpha = minimumReadableFraction(base) {
        readable(fill.copy(alpha = it * surfaceColor.alpha).compositeOver(background))
    }
    return fill.copy(alpha = alpha * surfaceColor.alpha)
}

private inline fun minimumReadableFraction(start: Float, readable: (Float) -> Boolean): Float {
    var low = start
    var high = 1f
    repeat(12) {
        val candidate = (low + high) / 2f
        if (readable(candidate)) high = candidate else low = candidate
    }
    return high
}
