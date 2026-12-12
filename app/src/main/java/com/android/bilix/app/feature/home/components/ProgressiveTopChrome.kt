package com.android.bilix.app.feature.home.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.performance.isLowBlurBudgetForced
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlurEffect
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur

internal const val BILIPAI_PROGRESSIVE_TOP_BLUR_RADIUS_DP = 10f

/** 顶栏普通磨砂模糊半径；首页顶栏与共用顶栏衬底共用。 */
internal const val BILIPAI_TOP_CHROME_BLUR_RADIUS_DP = 25f
internal const val BILIPAI_PROGRESSIVE_TOP_BLUR_START_FRACTION = 0f
internal const val BILIPAI_PROGRESSIVE_TOP_BLUR_FALLOFF_CURVE = 1.25f
private const val BILIPAI_PROGRESSIVE_TOP_BLUR_MIN_EXTENSION_DP = 20f
private const val BILIPAI_PROGRESSIVE_TOP_BLUR_EXTRA_EXTENSION_DP = 28f
private val BiliPaiProgressiveTopBlurShape = RoundedCornerShape(
    bottomStart = 28.dp,
    bottomEnd = 28.dp,
)

/**
 * Shared progressive top blur gradient preset inspired by HyperIsland's top status bar design.
 * Smooth continuous falloff from status-bar top edge (0f) toward the clear edge.
 *
 * Preserves gradient = ProgressiveBlur.Top contract for policy tests.
 */
internal val BILIPAI_PROGRESSIVE_TOP_BLUR_DEFAULT_GRADIENT: ProgressiveBlur = ProgressiveBlur.Top.copy(
    startFraction = 0f,
    endFraction = 1f,
    curve = BILIPAI_PROGRESSIVE_TOP_BLUR_FALLOFF_CURVE,
)

internal fun shouldUseBiliPaiProgressiveTopBlur(
    enabled: Boolean,
    hasBackdrop: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT,
    blurRadiusDp: Float = BILIPAI_PROGRESSIVE_TOP_BLUR_RADIUS_DP,
): Boolean = enabled && hasBackdrop && sdkInt >= Build.VERSION_CODES.TIRAMISU &&
    blurRadiusDp.isFinite() && blurRadiusDp > 0.001f

/**
 * 顶栏衬底与首页同一套判定：能采样页面内容、未强制低模糊预算、且系统支持 RenderEffect（API 31+）才画模糊，
 * 否则退成不透明底色。门槛与仓库里 RenderEffect 系的 haze 一致（shouldAllowRenderEffectBackedHazeEffect）；
 * miuix 模糊在 API 31 以下的行为未核实，保守按不出效果处理，保证正文不会从顶栏透出。
 */
internal fun shouldUseBiliPaiTopChromeSlabBlur(
    hasBackdrop: Boolean,
    lowBlurBudget: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Boolean = hasBackdrop && !lowBlurBudget && sdkInt >= Build.VERSION_CODES.S

internal fun resolveProgressiveTopBlurBottomExtension(
    enabled: Boolean,
    endFraction: Float,
): Dp = if (enabled) {
    (
        BILIPAI_PROGRESSIVE_TOP_BLUR_MIN_EXTENSION_DP +
            endFraction.coerceIn(0f, 1f) * BILIPAI_PROGRESSIVE_TOP_BLUR_EXTRA_EXTENSION_DP
    ).dp
} else {
    0.dp
}

internal fun shouldExtendProgressiveTopBlurBelowTabs(
    progressiveBlurEnabled: Boolean,
    tabRowIncludedInBlur: Boolean,
): Boolean = progressiveBlurEnabled && !tabRowIncludedInBlur

/** 顶栏普通磨砂：模糊在下，遮色由调用方叠加；首页顶栏与共用顶栏衬底共用同一半径。 */
@Composable
internal fun Modifier.biliPaiTopChromeBlur(
    backdrop: Backdrop,
    shape: Shape = androidx.compose.ui.graphics.RectangleShape,
): Modifier {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val blurRadiusPx = with(density) { BILIPAI_TOP_CHROME_BLUR_RADIUS_DP.dp.toPx() }
    val shapeBlock = remember(shape) { { shape } }
    // 普通磨砂也保持效果回调身份，滚动引发的无关重组不重建效果缓存。
    return this.then(
        remember(backdrop, shapeBlock, blurRadiusPx) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = shapeBlock,
                effects = { blur(blurRadiusPx, blurRadiusPx) },
            )
        }
    )
}

/** 在调用处解析材质并复用绘制节点，避免每个顶栏再创建一层修饰器组合。 */
@Composable
internal fun Modifier.biliPaiProgressiveTopBlur(
    backdrop: Backdrop?,
    enabled: Boolean,
    shape: Shape = BiliPaiProgressiveTopBlurShape,
    blurRadiusDp: Float = BILIPAI_PROGRESSIVE_TOP_BLUR_RADIUS_DP,
    gradient: ProgressiveBlur = BILIPAI_PROGRESSIVE_TOP_BLUR_DEFAULT_GRADIENT,
    colors: BlurColors = BlurColors(),
    progressiveCompositeEnabled: Boolean = true,
): Modifier {
    if (
        !shouldUseBiliPaiProgressiveTopBlur(
            enabled = enabled,
            hasBackdrop = backdrop != null,
            blurRadiusDp = blurRadiusDp,
        )
    ) {
        return this
    }
    val source = requireNotNull(backdrop)
    if (isLowBlurBudgetForced()) return this
    // 渲染方案与玻璃开关独立，各主题保留自己的几何、底色和淡出参数。
    // 自定义调色仍交给原有材质链，避免官方路径丢失扩展混色语义。
    if (isOfficialProgressiveBlurSupported() && colors == BlurColors()) {
        val renderer = com.android.bilix.app.core.ui.blur.LocalProgressiveBlurRenderer.current
        if (renderer == com.android.bilix.app.core.store.home.ProgressiveBlurRenderer.ANDROID) {
            val official = rememberOfficialProgressiveTopBlur(shape, blurRadiusDp, gradient)
            if (official != null) return this.then(official)
        }
    }
    val continuousSource = com.android.bilix.app.core.ui.blur.rememberContinuousBackdrop(source)
    // 材质不变时复用形状和效果回调，避免无关重组重建渐进合成与清晰端效果。
    // 尺寸与背景内容变化仍由绘制节点更新，不缓存画面帧。
    val effect = remember(continuousSource, shape, blurRadiusDp, gradient, colors, progressiveCompositeEnabled) {
        if (progressiveCompositeEnabled) Modifier.progressiveTextureBlur(
            backdrop = continuousSource,
            shape = shape,
            blurRadius = blurRadiusDp,
            gradient = gradient,
            colors = colors,
        ) else Modifier.drawBackdrop(
            backdrop = continuousSource,
            shape = { shape },
            effects = {
                // Omitting progressiveGradient avoids the downscaled multi-level composite.
                // The effect itself still varies the blur radius continuously with height.
                progressiveTextureBlurEffect(
                    blurRadiusX = blurRadiusDp,
                    gradient = gradient,
                    colors = colors,
                )
            },
        )
    }
    return this.then(effect)
}

/** Convenience overload that blends [surfaceColor] into the progressive blur shader pass. */
@Composable
internal fun Modifier.biliPaiProgressiveTopBlur(
    backdrop: Backdrop?,
    enabled: Boolean,
    surfaceColor: Color,
    shape: Shape = BiliPaiProgressiveTopBlurShape,
    blurRadiusDp: Float = BILIPAI_PROGRESSIVE_TOP_BLUR_RADIUS_DP,
    gradient: ProgressiveBlur = BILIPAI_PROGRESSIVE_TOP_BLUR_DEFAULT_GRADIENT,
): Modifier {
    val blurColors = remember(surfaceColor) {
        if (surfaceColor.alpha > 0.001f) {
            BlurColors(blendColors = listOf(BlendColorEntry(color = surfaceColor)))
        } else {
            BlurColors()
        }
    }
    return biliPaiProgressiveTopBlur(
        backdrop = backdrop,
        enabled = enabled,
        shape = shape,
        blurRadiusDp = blurRadiusDp,
        gradient = gradient,
        colors = blurColors,
    )
}

/** 仅在壁纸实际属于当前顶栏背景时取色，避免个人头图被全局壁纸染色。 */
@androidx.compose.runtime.Composable
internal fun currentTopChromeWallpaperPalette(surfaceColor: Color): com.android.bilix.app.feature.home.components.cards.WallpaperPalette? {
    if (surfaceColor.alpha <= 0f) return null
    val route = com.android.bilix.app.core.ui.transition.LocalVideoCardSharedElementSourceRoute.current
        ?.substringBefore('?')?.substringBefore('/')
    val visible = com.android.bilix.app.core.ui.LocalGlobalWallpaperBackdropVisible.current || route == "home"
    if (!visible || route == "profile") return null
    return com.android.bilix.app.feature.home.components.cards.LocalWallpaperPalette.current
}

/**
 * 共用顶栏。衬底始终绘制：能采样页面内容时是磨砂（模糊在下、遮色在上），
 * 采不到背景或低模糊预算时退成不透明底色；底边不透明，正文不会穿过顶栏。
 * 顶栏渐进模糊仍按设置画在衬底之上，壁纸可读性保护随之保留。
 *
 * When [extendBelowBounds] is false (default) the progressive blur is confined to the chrome's own height
 * and does not bleed below its bottom edge into content or lists under the bar.
 * The blur effect inside the chrome itself is unchanged.
 */
@androidx.compose.runtime.Composable
internal fun BiliPaiImmersiveTopBar(
    backdrop: Backdrop?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    surfaceColor: Color = MaterialTheme.colorScheme.background,
    extendBelowBounds: Boolean = false,
    progressiveCompositeEnabled: Boolean = true,
    iconSurfaceColor: Color = Color.Transparent,
    /**
     * 是否在整条顶栏上画衬底。标题自带玻璃胶囊时关掉：
     * 否则胶囊下面又会垫回一整块矩形磨砂底。
     * 关掉衬底时渐进模糊带也一并关掉，否则胶囊后面仍是一整条矩形模糊带。
     */
    drawSurface: Boolean = true,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    val lowBlurBudget = isLowBlurBudgetForced()
    // 衬底关掉时渐进模糊带跟着关：胶囊自带材质，不需要再叠一条整宽模糊带。
    val active = drawSurface &&
        shouldUseBiliPaiProgressiveTopBlur(enabled, backdrop != null) && !lowBlurBudget
    val slabBlurAvailable = shouldUseBiliPaiTopChromeSlabBlur(
        hasBackdrop = backdrop != null,
        lowBlurBudget = lowBlurBudget,
    )
    val wallpaperPalette = currentTopChromeWallpaperPalette(surfaceColor)
    val readability = wallpaperPalette?.readability
    // 渐隐取色属于顶部特效，玻璃和原生路径共用；特效关闭后的背景不参与。
    val fadeColor = resolveTopChromeFadeColor(
        surfaceColor = surfaceColor,
        foregroundColor = MaterialTheme.colorScheme.onSurface,
        blurred = active,
        backgroundColor = wallpaperPalette?.topColor,
        readabilityBand = readability?.top,
    )
    // 壁纸可读性保护属于渐进模糊材质：衬底遮色被渐进层盖住后，仍要保住控件区的对比度。
    val drawProtectionFade = active && readability != null
    val protectedFraction = if (readability != null) 0.65f else 0f
    val fadeBrush = if (drawProtectionFade) {
        remember(fadeColor, protectedFraction) {
            androidx.compose.ui.graphics.Brush.verticalGradient(
                colorStops = com.android.bilix.app.core.ui.blur.ProgressiveFadeDefaults.createStops(
                    fadeColor, protectedFraction = protectedFraction,
                ).toTypedArray(),
            )
        }
    } else null
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .then(
                if (drawSurface && slabBlurAvailable) {
                    Modifier.biliPaiTopChromeBlur(requireNotNull(backdrop))
                } else {
                    Modifier
                }
            )
            .then(
                if (drawSurface) {
                    Modifier.background(resolveTopChromeSlabSurfaceColor(surfaceColor, slabBlurAvailable))
                } else {
                    Modifier
                }
            )
            .then(modifier),
    ) {
        // 渐进模糊与壁纸保护共用相同绘制边界：先绘制模糊，再叠加渐隐，不增加第二个测量层。
        if (active) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val extension = resolveProgressiveTopBlurBottomExtension(
                            enabled = extendBelowBounds,
                            endFraction = BILIPAI_PROGRESSIVE_TOP_BLUR_DEFAULT_GRADIENT.endFraction,
                        ).roundToPx()
                        val extended = constraints.copy(
                            minHeight = constraints.minHeight + extension,
                            maxHeight = constraints.maxHeight + extension,
                        )
                        val placeable = measurable.measure(extended)
                        layout(placeable.width, placeable.height - extension) {
                            placeable.placeRelative(0, 0)
                        }
                    }
                    .biliPaiProgressiveTopBlur(
                        backdrop = backdrop,
                        enabled = active,
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        progressiveCompositeEnabled = progressiveCompositeEnabled,
                    )
                    .then(if (fadeBrush != null) Modifier.background(fadeBrush) else Modifier),
            )
        }
        // 衬底始终在位：顶栏内容不再自绘底色。衬底能采样页面内容时图标表面色原样透传
        // （全透明即纯玻璃采样）；衬底退成不透明时按底色合成，图标 dock 与实色顶栏一致。
        val iconBackground = if (slabBlurAvailable || !drawSurface) {
            iconSurfaceColor
        } else {
            iconSurfaceColor.compositeOver(surfaceColor)
        }
        androidx.compose.runtime.CompositionLocalProvider(
            com.android.bilix.app.core.ui.components.LocalAppTopBarSurfaceColor provides iconBackground,
            com.android.bilix.app.core.ui.LocalImmersiveTopChromeActive provides true,
            content = content,
        )
    }
}
