package com.android.bilix.app.feature.anime4k.gl

import android.content.Context
import android.opengl.GLES20
import android.opengl.Matrix
import com.android.bilix.app.plugin.sdk.Anime4KConfig
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class Anime4KDetachedInputReleaseTest {
    // 生产把 cacheDir 直接透传给着色器二进制缓存（GlProgramBinaryCache.kt:84 会读
    // File(parent, 子目录名) 的 parent.path），mock 出来的 File 假对象 path 为 null 会 NPE，
    // 所以这里给一个真实临时目录，用完删掉。
    private lateinit var cacheDir: File

    @BeforeTest
    fun setUp() {
        cacheDir = Files.createTempDirectory("anime4k-test-cache").toFile()
    }

    @AfterTest
    fun tearDown() {
        cacheDir.deleteRecursively()
        unmockkAll()
    }

    @Test
    fun skippedGlCleanupStillReleasesNativeInputExactlyOnceWithoutGles() {
        mockkStatic(Matrix::class)
        every { Matrix.setIdentityM(any(), any()) } just Runs
        mockkStatic(GLES20::class)
        every { GLES20.glDeleteTextures(any(), any<IntArray>(), any()) } just Runs
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context
        // 生产把 cacheDir 直接透传给着色器二进制缓存（GlProgramBinaryCache.kt:84 会读
        // File(parent, 子目录名) 的 parent.path），mock 出来的 File 假对象 path 为 null 会 NPE。
        every { context.cacheDir } returns cacheDir
        val notifications = mutableListOf<android.view.Surface?>()
        val renderer = Anime4KPipelineRenderer(
            context, Anime4KConfig(), {}, notifications::add, {}, {},
        )
        val input = mockk<Anime4KInputSurface>(relaxed = true)
        val inputField = Anime4KPipelineRenderer::class.java.getDeclaredField("inputSurface")
            .apply { isAccessible = true }
        val textureField = Anime4KPipelineRenderer::class.java.getDeclaredField("externalTextureId")
            .apply { isAccessible = true }
        inputField.set(renderer, input)
        textureField.setInt(renderer, 42)

        renderer.releaseInputAfterThreadExit()
        renderer.releaseInputAfterThreadExit()

        verify(exactly = 1) { input.release() }
        verify(exactly = 0) { GLES20.glDeleteTextures(any(), any<IntArray>(), any()) }
        assertNull(inputField.get(renderer))
        assertEquals(0, textureField.getInt(renderer))
        assertEquals(listOf<android.view.Surface?>(null), notifications)
    }
}
