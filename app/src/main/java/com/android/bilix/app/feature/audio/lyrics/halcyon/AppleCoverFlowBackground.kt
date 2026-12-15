package com.android.bilix.app.feature.audio.lyrics.halcyon
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Apple-Music-style "flowing" cover background, ported from LunaBeat's dynamic background.
 *
 * The key difference from a naive Compose-Canvas flow effect (which recomputes full-screen gradients
 * and blur on the UI thread every frame) is that all pixel work happens **off the UI thread on a
 * tiny downsampled bitmap**, throttled to ~24 fps, and the UI thread merely blits + upscales the
 * result in the draw phase so frame updates do not invalidate composition.
 *
 *  - the frame bitmap is rendered at ~1/16 (1/24 on high-dpi) of viewport size — pixel cost ≈ 1/256;
 *  - three slowly counter-rotating, over-saturated copies of the cover are blended, then box-blurred,
 *    producing an organic "aurora" flow with very cheap, long-period motion (70 s / 90 s / 120 s);
 *  - regeneration is quantized to [FRAME_INTERVAL_MS] buckets and runs on [Dispatchers.Default];
 *  - the animation clock freezes while the player surface is hidden (via [LocalPlayerSurfaceActive]).
 */
private const val FRAME_INTERVAL_MS = 32L

// 暗色流动帧的亮部保护边界（线性光亮度）：低于膝点的像素完全不动，高于膝点的部分连续压缩到上限以内。
internal const val AppleFlowHighlightKnee = 0.06f
private const val AppleFlowHighlightCeiling = 0.08f

private const val APPLE_FLOW_LINEAR_TABLE_SIZE = 4096

private fun appleFlowSrgbByteToLinear(value: Int): Float {
    val encoded = value / 255f
    return if (encoded <= 0.04045f) encoded / 12.92f else ((encoded + 0.055f) / 1.055f).pow(2.4f)
}

private fun appleFlowLinearToSrgbByte(linear: Float): Int {
    val encoded = if (linear <= 0.0031308f) linear * 12.92f else 1.055f * linear.pow(1f / 2.4f) - 0.055f
    return (encoded * 255f).roundToInt().coerceIn(0, 255)
}

// 一次性预计算（类加载时），逐像素只查表，不做幂运算。
private val APPLE_FLOW_SRGB_TO_LINEAR = FloatArray(256) { appleFlowSrgbByteToLinear(it) }
private val APPLE_FLOW_LINEAR_TO_SRGB = IntArray(APPLE_FLOW_LINEAR_TABLE_SIZE + 1) {
    appleFlowLinearToSrgbByte(it.toFloat() / APPLE_FLOW_LINEAR_TABLE_SIZE)
}

private fun appleFlowEncodeLinear(linear: Float): Int =
    APPLE_FLOW_LINEAR_TO_SRGB[(linear * APPLE_FLOW_LINEAR_TABLE_SIZE).roundToInt().coerceIn(0, APPLE_FLOW_LINEAR_TABLE_SIZE)]

/** 线性光下等比例缩放 RGB，保留透明度。模糊和背景色采用相同的亮度上限。 */
internal fun protectAppleFlowHighlights(argb: Int): Int {
    val red = (argb ushr 16) and 0xff
    val green = (argb ushr 8) and 0xff
    val blue = argb and 0xff
    val linearRed = APPLE_FLOW_SRGB_TO_LINEAR[red]
    val linearGreen = APPLE_FLOW_SRGB_TO_LINEAR[green]
    val linearBlue = APPLE_FLOW_SRGB_TO_LINEAR[blue]
    val luminance = 0.2126f * linearRed + 0.7152f * linearGreen + 0.0722f * linearBlue
    if (luminance <= AppleFlowHighlightKnee) return argb
    val excess = luminance - AppleFlowHighlightKnee
    val headroom = AppleFlowHighlightCeiling - AppleFlowHighlightKnee
    val scale = (AppleFlowHighlightKnee + headroom * excess / (excess + headroom)) / luminance
    return (argb and 0xff000000.toInt()) or
        (appleFlowEncodeLinear(linearRed * scale) shl 16) or
        (appleFlowEncodeLinear(linearGreen * scale) shl 8) or
        appleFlowEncodeLinear(linearBlue * scale)
}

private class AppleFlowRenderWorkspace(viewportW: Int, viewportH: Int, densityDpi: Int) {
    private val downsample = appleFlowDownsampleFactor(densityDpi)
    private fun frameSize(px: Int) = ((px * 1.3f) / downsample).roundToInt().coerceAtLeast(1)
    val frame = Bitmap.createBitmap(frameSize(viewportW), frameSize(viewportH), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(frame)
    val pixels = IntArray(frame.width * frame.height)
    val temp = IntArray(pixels.size)
    val matrix = Matrix()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(2.5f) })
    }
}

@Composable
internal fun AppleCoverFlowBackground(
    coverBitmap: Bitmap?,
    backgroundColor: Color,
    isDark: Boolean,
    isPlaying: Boolean,
    animate: Boolean = true,
    blur: Float = 60f,
    modifier: Modifier = Modifier,
    fallbackColor: Color = backgroundColor,
    reduceMotion: Boolean = false,
) {
    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi
    val settingsManager = remember(context) { HalcyonLyricSettings }
    val speed = HalcyonLyricSettings.playerAppleFlowSpeed

    // Pre-scale the cover once to a small source; it is drawn into an even smaller frame canvas, so a
    // large source only wastes memory bandwidth.
    val sourceBitmap = remember(coverBitmap) { coverBitmap?.scaledForFlowSource() }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    // 只累计可见且正在播放的时间，暂停、遮挡和换封面都延续当前相位。
    val animationGate = com.android.bilix.app.core.ui.rememberDecorativeAnimationGate()
    val surfaceActive = animationGate.active && LocalPlayerSurfaceActive.current
    val flowAnimating = sourceBitmap != null && animate && isPlaying && !reduceMotion && surfaceActive
    val phaseClock = remember { longArrayOf(0L) }

    val normalizedBlur = blur.coerceIn(30f, 100f)
    val washPrimary = remember(backgroundColor, isDark) {
        if (isDark) {
            blendColors(backgroundColor, Color.Black, 0.28f).copy(alpha = 0.34f)
        } else {
            blendColors(backgroundColor, Color.White, 0.22f).copy(alpha = 0.26f)
        }
    }.toArgb()
    val washSecondary = remember(isDark) {
        if (isDark) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.14f)
    }.toArgb()

    // 新封面的首张流动帧准备好后再混合，旧帧只用于过渡，不额外启动背景渲染器。
    var frameBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var previousFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    var renderedSource by remember { mutableStateOf<Bitmap?>(null) }
    val artworkReveal = remember { Animatable(0f) }
    LaunchedEffect(renderedSource, sourceBitmap == null, surfaceActive, reduceMotion) {
        if (sourceBitmap == null) {
            if (!surfaceActive || reduceMotion) artworkReveal.snapTo(0f)
            else artworkReveal.animateTo(0f, tween(450))
            frameBitmap = null
            previousFrame = null
            renderedSource = null
            return@LaunchedEffect
        }
        if (renderedSource == null || renderedSource !== sourceBitmap) return@LaunchedEffect
        if (!surfaceActive || reduceMotion) artworkReveal.snapTo(1f)
        else artworkReveal.animateTo(1f, tween(450))
        previousFrame = null
    }
    // 将相位推进与离屏帧渲染合并在单个长生命周期协程中，避免 30fps 重组整棵子树和重建协程。
    LaunchedEffect(
        sourceBitmap,
        viewportSize,
        normalizedBlur,
        densityDpi,
        washPrimary,
        washSecondary,
        speed,
        flowAnimating,
        isDark,
    ) {
        val cover = sourceBitmap
        val w = viewportSize.width
        val h = viewportSize.height
        if (cover == null || w <= 0 || h <= 0) {
            return@LaunchedEffect
        }
        val workspace = withContext(Dispatchers.Default) { AppleFlowRenderWorkspace(w, h, densityDpi) }
        var lastFrameTimeMs: Long? = null
        suspend fun renderCurrentPhaseFrame() {
            val frameTimeMs = (scaledAppleFlowTimeMs(phaseClock[0], speed) / FRAME_INTERVAL_MS) * FRAME_INTERVAL_MS
            if (frameTimeMs == lastFrameTimeMs) return
            val next = withContext(Dispatchers.Default) {
                workspace.createAppleFlowFrameBitmap(
                    cover, frameTimeMs, normalizedBlur, washPrimary, washSecondary, isDark
                ).asImageBitmap()
            }
            if (renderedSource !== cover) {
                previousFrame = frameBitmap
                artworkReveal.snapTo(if (reduceMotion || !surfaceActive) 1f else 0f)
                renderedSource = cover
            }
            frameBitmap = next
            lastFrameTimeMs = frameTimeMs
        }

        renderCurrentPhaseFrame()
        if (!flowAnimating) return@LaunchedEffect

        var previousNanos = System.nanoTime()
        while (isActive) {
            delay(FRAME_INTERVAL_MS)
            val now = System.nanoTime()
            phaseClock[0] = advanceAppleFlowTimeMs(phaseClock[0], (now - previousNanos) / 1_000_000L)
            previousNanos = now
            renderCurrentPhaseFrame()
        }
    }

    val scrimBrush = remember(isDark) {
        val scrim = if (isDark) Color.Black else Color.White
        Brush.verticalGradient(
            colors = listOf(
                scrim.copy(alpha = if (isDark) 0.18f else 0.14f),
                Color.Transparent,
                scrim.copy(alpha = if (isDark) 0.30f else 0.22f)
            )
        )
    }

    val readableFallback = remember(fallbackColor, isDark) {
        if (isDark) Color(protectAppleFlowHighlights(fallbackColor.toArgb())) else fallbackColor
    }
    Box(modifier = modifier.background(readableFallback).then(animationGate.modifier)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .onSizeChanged { viewportSize = it }
                .drawBehind {
                    val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    if (dst.width <= 0 || dst.height <= 0) return@drawBehind
                    previousFrame?.let { previous ->
                        drawImage(previous, dstSize = dst)
                    }
                    frameBitmap?.let { ready ->
                        drawImage(ready, dstSize = dst, alpha = artworkReveal.value)
                    }
                }
        )
        // Soft scrim so foreground text stays legible.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (previousFrame != null) 1f else artworkReveal.value
                }
                .background(scrimBrush)
        )
    }
}

internal fun scaledAppleFlowTimeMs(elapsedMs: Long, speedTenths: Int): Long =
    elapsedMs.coerceAtLeast(0L) * speedTenths.coerceIn(5, 60) / 10L

internal fun advanceAppleFlowTimeMs(currentMs: Long, elapsedMs: Long, active: Boolean = true): Long =
    currentMs.coerceAtLeast(0L) + if (active) elapsedMs.coerceIn(0L, 100L) else 0L

internal fun Bitmap.scaledForFlowSource(maxDimension: Int = 256): Bitmap {
    val longest = max(width, height)
    if (longest <= maxDimension || longest <= 0) return this
    val scale = maxDimension.toFloat() / longest
    return Bitmap.createScaledBitmap(
        this,
        (width * scale).roundToInt().coerceAtLeast(1),
        (height * scale).roundToInt().coerceAtLeast(1),
        true
    )
}

private fun appleFlowDownsampleFactor(densityDpi: Int): Float = if (densityDpi >= 420) 24f else 16f

/**
 * Renders one flow frame into a tiny bitmap. All heavy work is confined to this ~1/16-scale canvas.
 */
private fun AppleFlowRenderWorkspace.createAppleFlowFrameBitmap(
    cover: Bitmap,
    timeMs: Long,
    blur: Float,
    washPrimaryArgb: Int,
    washSecondaryArgb: Int,
    isDark: Boolean,
): Bitmap {
    val w = frame.width
    val h = frame.height
    canvas.drawColor(0, PorterDuff.Mode.CLEAR)

    // Oversize the drawn cover so rotation never exposes canvas edges; the excess is cropped later.
    val diagonal = (max(w, h) * 1.3f).roundToInt().coerceAtLeast(1).toFloat()
    val coverScale = diagonal / max(cover.height, 1)
    val translateX = -(diagonal - w) / 2f
    val translateY = -(diagonal - h) / 2f
    val rotatePivot = diagonal / 2f
    val centerX = w / 2f
    val centerY = h / 2f

    val rot = (timeMs % 70_000L) / 70_000f * 360f
    drawFlowLayer(
        canvas, cover, paint, matrix, coverScale, rotatePivot, translateX, translateY,
        w.toFloat(), h.toFloat(), centerX, centerY,
        rotation = (timeMs % 120_000L) / 120_000f * -360f, offsetXFactor = 0f, offsetYFactor = 0f, extraRotation = null
    )
    drawFlowLayer(
        canvas, cover, paint, matrix, coverScale, rotatePivot, translateX, translateY,
        w.toFloat(), h.toFloat(), centerX, centerY,
        rotation = (timeMs % 90_000L) / 90_000f * 360f, offsetXFactor = -0.95f, offsetYFactor = -0.7f, extraRotation = null
    )
    drawFlowLayer(
        canvas, cover, paint, matrix, coverScale, rotatePivot, translateX, translateY,
        w.toFloat(), h.toFloat(), centerX, centerY,
        rotation = rot, offsetXFactor = -0.5f, offsetYFactor = 0.7f, extraRotation = rot
    )

    canvas.drawColor(washPrimaryArgb)
    canvas.drawColor(washSecondaryArgb)

    val blurRadius = (((blur.coerceIn(30f, 100f) - 30f) / 70f) * 17f + 8f).roundToInt().coerceIn(8, 25)
    blurBitmapInPlace(frame, blurRadius, this, protectHighlights = isDark)

    // Center-crop the 1.3x overscan.
    val cropW = (w / 1.3f).roundToInt().coerceIn(1, w)
    val cropH = (h / 1.3f).roundToInt().coerceIn(1, h)
    val cropped = Bitmap.createBitmap(
        frame,
        (w - cropW) / 2,
        (h - cropH) / 2,
        cropW,
        cropH
    )
    if (cropped !== frame) return cropped
    return checkNotNull(frame.copy(Bitmap.Config.ARGB_8888, frame.isMutable))
}

private fun drawFlowLayer(
    canvas: Canvas,
    cover: Bitmap,
    paint: Paint,
    matrix: Matrix,
    scale: Float,
    rotatePivot: Float,
    translateX: Float,
    translateY: Float,
    viewW: Float,
    viewH: Float,
    centerX: Float,
    centerY: Float,
    rotation: Float,
    offsetXFactor: Float,
    offsetYFactor: Float,
    extraRotation: Float?
) {
    matrix.reset()
    matrix.setScale(scale, scale)
    matrix.postRotate(rotation, rotatePivot, rotatePivot)
    matrix.postTranslate(translateX, translateY)
    if (offsetXFactor != 0f || offsetYFactor != 0f) {
        matrix.postTranslate(viewW * offsetXFactor, viewH * offsetYFactor)
    }
    if (extraRotation != null) {
        matrix.postRotate(extraRotation, centerX, centerY)
    }
    canvas.drawBitmap(cover, matrix, paint)
}

/** Pure-CPU two-pass box blur over a small pixel array; cheap because the input frame is tiny. */
private fun blurBitmapInPlace(
    bitmap: Bitmap,
    radius: Int,
    scratch: AppleFlowRenderWorkspace,
    protectHighlights: Boolean,
) {
    val r = radius
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 1 || height <= 1) return

    val pixels = scratch.pixels
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val window = r * 2 + 1

    // Horizontal pass.
    val temp = scratch.temp
    for (y in 0 until height) {
        val rowStart = y * width
        var a = 0; var red = 0; var green = 0; var blue = 0
        for (k in -r..r) {
            val p = pixels[rowStart + k.coerceIn(0, width - 1)]
            a += (p ushr 24) and 0xff
            red += (p ushr 16) and 0xff
            green += (p ushr 8) and 0xff
            blue += p and 0xff
        }
        for (x in 0 until width) {
            temp[rowStart + x] = ((a / window) shl 24) or ((red / window) shl 16) or ((green / window) shl 8) or (blue / window)
            val outIdx = rowStart + (x - r).coerceIn(0, width - 1)
            val inIdx = rowStart + (x + r + 1).coerceIn(0, width - 1)
            val pOut = pixels[outIdx]
            val pIn = pixels[inIdx]
            a += ((pIn ushr 24) and 0xff) - ((pOut ushr 24) and 0xff)
            red += ((pIn ushr 16) and 0xff) - ((pOut ushr 16) and 0xff)
            green += ((pIn ushr 8) and 0xff) - ((pOut ushr 8) and 0xff)
            blue += (pIn and 0xff) - (pOut and 0xff)
        }
    }

    // Vertical pass.
    for (x in 0 until width) {
        var a = 0; var red = 0; var green = 0; var blue = 0
        for (k in -r..r) {
            val p = temp[k.coerceIn(0, height - 1) * width + x]
            a += (p ushr 24) and 0xff
            red += (p ushr 16) and 0xff
            green += (p ushr 8) and 0xff
            blue += p and 0xff
        }
        for (y in 0 until height) {
            val packed = ((a / window) shl 24) or ((red / window) shl 16) or ((green / window) shl 8) or (blue / window)
            // 亮部保护并入垂直模糊的输出写入里，不额外扫描一遍帧。
            pixels[y * width + x] = if (protectHighlights) protectAppleFlowHighlights(packed) else packed
            val outIdx = (y - r).coerceIn(0, height - 1) * width + x
            val inIdx = (y + r + 1).coerceIn(0, height - 1) * width + x
            val pOut = temp[outIdx]
            val pIn = temp[inIdx]
            a += ((pIn ushr 24) and 0xff) - ((pOut ushr 24) and 0xff)
            red += ((pIn ushr 16) and 0xff) - ((pOut ushr 16) and 0xff)
            green += ((pIn ushr 8) and 0xff) - ((pOut ushr 8) and 0xff)
            blue += (pIn and 0xff) - (pOut and 0xff)
        }
    }

    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
}

private fun blendColors(a: Color, b: Color, t: Float): Color {
    val s = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * s,
        green = a.green + (b.green - a.green) * s,
        blue = a.blue + (b.blue - a.blue) * s,
        alpha = a.alpha + (b.alpha - a.alpha) * s
    )
}
