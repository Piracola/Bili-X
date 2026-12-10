package com.android.bilix.app.feature.video.ambient

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** Destination ownership remains with the source until the platform callback finishes. */
internal interface AmbientFrameSource {
    suspend fun capture(width: Int, height: Int): Bitmap?
    fun release()
    fun boundsInWindow(): androidx.compose.ui.geometry.Rect? = null
}

internal class ViewAmbientFrameSource(private val view: View) : AmbientFrameSource {
    private var scratch: Bitmap? = null
    private val location = IntArray(2)
    override fun boundsInWindow(): androidx.compose.ui.geometry.Rect? {
        if (!view.isAttachedToWindow || view.width <= 0 || view.height <= 0) return null
        view.getLocationInWindow(location)
        return androidx.compose.ui.geometry.Rect(
            location[0].toFloat(), location[1].toFloat(),
            (location[0] + view.width).toFloat(), (location[1] + view.height).toFloat(),
        )
    }
    override suspend fun capture(width: Int, height: Int): Bitmap? = withContext(Dispatchers.Main.immediate) {
        if (!view.isAttachedToWindow || view.width <= 0 || view.height <= 0) return@withContext null
        val destination = scratch?.takeIf { it.width == width && it.height == height }
            ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                scratch?.recycle(); scratch = it
            }
        when (view) {
            is TextureView -> if (view.isAvailable) view.getBitmap(destination) else null
            is SurfaceView -> {
                if (!view.holder.surface.isValid) return@withContext null
                // PixelCopy has no cancellation API. Wait for completion before returning its
                // buffer, including on lifecycle cancellation. The controller discards late data.
                withContext(NonCancellable) {
                    suspendCoroutine { continuation ->
                        try {
                            PixelCopy.request(view, destination, { result ->
                                continuation.resume(destination.takeIf { result == PixelCopy.SUCCESS })
                            }, Handler(Looper.getMainLooper()))
                        } catch (_: IllegalArgumentException) { continuation.resume(null) }
                    }
                }
            }
            else -> null
        }
    }
    override fun release() { scratch?.recycle(); scratch = null }
}

internal data class AmbientRenderFrame(
    val raw: ImageBitmap,
    val refreshGeneration: Int = 0,
)

@Stable
internal class AmbientPresentation {
    private var bindingOwner: Any? = null
    var current by mutableStateOf<AmbientRenderFrame?>(null)
    var requiredRefresh by mutableStateOf(0)
    var videoBoundsInWindow: () -> androidx.compose.ui.geometry.Rect? by mutableStateOf({ null })
    fun clear() { current = null }

    fun claimBinding(owner: Any) { bindingOwner = owner }

    /** 旧输出的退出回调不能清除新输出；同时解除捕获视频 View 的几何回调。 */
    fun releaseBinding(owner: Any): Boolean {
        if (bindingOwner !== owner) return false
        bindingOwner = null
        videoBoundsInWindow = { null }
        return true
    }
}

internal data class AmbientRunPolicy(
    val active: Boolean,
    val playing: Boolean,
    val saving: Boolean,
    val refreshGeneration: Int,
)

/** A stopped sampler owns no timer; only a new observable policy can wake it. */
internal suspend fun awaitAmbientSamplePolicy(
    lastRefresh: Int,
    policy: () -> AmbientRunPolicy,
): AmbientRunPolicy = snapshotFlow { policy() }.first {
    it.active && shouldSampleAmbientFrame(it.playing, it.refreshGeneration, lastRefresh)
}

internal class AmbientFrameController(
    private val presentation: AmbientPresentation,
    private val clock: () -> Long = { SystemClock.elapsedRealtime() },
) {
    private val sessionMutex = Mutex()
    private var generation = 0L
    fun invalidate() { generation++; presentation.clear() }

    suspend fun run(
        source: AmbientFrameSource,
        width: Int,
        height: Int,
        onFrame: ((ImageBitmap?) -> Unit)? = null,
        policy: () -> AmbientRunPolicy,
    ) {
        val session = ++generation
        sessionMutex.withLock {
            val analyzer = AmbientFrameAnalyzer()
            val (w, h) = ambientSampleSize(width, height)
            val pixels = IntArray(w * h)
            var failures = 0
            var lastRefresh = -1
            try {
                while (currentCoroutineContext().isActive && generation == session) {
                    if (!policy().active) {
                        source.release()
                    }
                    // snapshotFlow waits without a timer while hidden or paused on the final frame.
                    val config = awaitAmbientSamplePolicy(lastRefresh, policy)
                    val started = clock()
                    val capturedBounds = source.boundsInWindow()
                    val sample = try { source.capture(w, h) }
                    catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (_: Exception) { null }
                    currentCoroutineContext().ensureActive()
                    if (generation != session || !policy().active || policy().refreshGeneration != config.refreshGeneration) continue
                    // Discard a copy taken while the video surface moved/resized.
                    if (capturedBounds != source.boundsInWindow()) { delay(16); continue }
                    if (sample == null) {
                        failures++
                        if (failures >= 3) {
                            delay(2000)
                            lastRefresh = -1
                            presentation.clear()
                            onFrame?.invoke(null)
                        } else {
                            // Surface 暂不可用（全屏切换重建中）：短间隔重试，避免模糊条回落黑底后
                            // 还要等满一个采样周期才恢复。
                            delay(100)
                        }
                        continue
                    } else {
                        val analyzed = withContext(Dispatchers.Default) {
                            // source 的复用缓冲在本轮处理完成前不会再次采样。
                            // 像素读取、快照复制和分析在同一 worker 顺序执行。
                            sample.getPixels(pixels, 0, w, 0, 0, w, h)
                            val copied = sample.copy(Bitmap.Config.ARGB_8888, false)
                                ?: return@withContext null
                            analyzer.analyze(pixels, started)
                            copied
                        } ?: continue
                        currentCoroutineContext().ensureActive()
                        if (generation != session || !policy().active || policy().refreshGeneration != config.refreshGeneration) continue
                        // Never recycle published images: Compose/RenderThread may still reference them.
                        val rawFrame = analyzed.asImageBitmap()
                        presentation.current = AmbientRenderFrame(rawFrame, config.refreshGeneration)
                        onFrame?.invoke(rawFrame)
                        failures = 0
                        lastRefresh = config.refreshGeneration
                    }
                    val dueAt = started + ambientIntervalMs(config.saving, analyzer.static)
                    // Seek/resume/foreground events interrupt the interval, not an in-flight
                    // PixelCopy. Its callback still owns the destination until completion.
                    val remaining = (dueAt - clock()).coerceAtLeast(0L)
                    if (remaining > 0L) {
                        withTimeoutOrNull(remaining) {
                            snapshotFlow { policy() }.first { latest ->
                                latest.active != config.active || latest.refreshGeneration != config.refreshGeneration ||
                                    latest.playing != config.playing || latest.saving != config.saving
                            }
                        }
                    }
                }
            } finally { source.release() }
        }
    }
}
