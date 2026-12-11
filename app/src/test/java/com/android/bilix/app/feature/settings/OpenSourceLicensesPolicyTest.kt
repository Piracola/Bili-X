package com.android.bilix.app.feature.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OpenSourceLicensesPolicyTest {

    @Test
    fun openSourceLibraries_coverRuntimeDependenciesAndLiquidGlassReferences() {
        val names = openSourceLibraries.map { it.name }.toSet()

        listOf(
            "Kotlin",
            "Jetpack Compose",
            "Miuix",
            "AndroidX Media3 / ExoPlayer",
            "OkHttp",
            "Retrofit",
            "Coil",
            "Haze",
            // "Compose Shimmer" 已移除：依赖本身已从 app/build.gradle.kts 删掉
            // （全仓 0 处 import，骨架屏用的是自研实现），不再随包分发，
            // 因此也不应继续出现在致谢列表里。
            "Cupertino",
            // "Backdrop" 已移除：35283629e「refactor(ui): migrate screens to Miuix backdrop」
            // 把 io.github.kyant0:backdrop 依赖换成 Miuix 自带 layerBackdrop，
            // 致谢条目随之删除；全仓已无 backdrop 依赖。
            "BBPlayer",
            "DanmakuRenderEngine",
            // "Cling" 已移除：193325e7「refactor: simplify dlna casting stack」删掉了
            // 依赖与致谢条目却没同步这份清单，这条测试自那时起一直是红的。
            // 现在全仓已无任何 Cling 引用，只在打包排除规则的注释里提过一次。
            "NanoHTTPD",
            "Turbine",
            "KernelSU"
        ).forEach { name ->
            assertTrue(name in names, "$name 应出现在开源致谢列表中")
        }
        // 已下架的依赖不该再回到致谢列表（删掉 Backdrop 条目时一并锁住）。
        assertFalse(names.contains("Backdrop"), "Backdrop 依赖已移除，不应再出现在致谢列表中")
    }

    @Test
    fun openSourceLibraries_showGitHubLinksAndLicenses() {
        assertTrue(openSourceLibraries.isNotEmpty())
        openSourceLibraries.forEach { library ->
            assertTrue(library.license.isNotBlank(), "${library.name} 需要注明开源许可")
            assertTrue(library.url.startsWith("https://github.com/"), "${library.name} 需要提供 GitHub 链接")
        }
        assertEquals(
            "https://github.com/tiann/KernelSU",
            openSourceLibraries.first { it.name == "KernelSU" }.url
        )
    }
}
