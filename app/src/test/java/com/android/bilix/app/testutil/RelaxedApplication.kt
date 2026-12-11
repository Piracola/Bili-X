package com.android.bilix.app.testutil

import android.app.Application
import io.mockk.every
import io.mockk.mockk
import java.io.File

/**
 * 进程内单例（设置、音频库的 DataStore）会记住这个 Application，
 * 只给 relaxed mock 会让 filesDir 返回 null，后续测试类读设置时就在 File 构造处空指针。
 * 这里给出真实可用目录，让所有复用它的测试类都拿到同一个健康上下文。
 */
internal fun relaxedApplication(): Application {
    val application = mockk<Application>(relaxed = true)
    val filesDir = File(System.getProperty("java.io.tmpdir") ?: ".", "bilipai-unit-test-files").apply { mkdirs() }
    every { application.applicationContext } returns application
    every { application.filesDir } returns filesDir
    return application
}
