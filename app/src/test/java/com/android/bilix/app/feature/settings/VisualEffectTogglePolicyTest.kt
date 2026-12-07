package com.android.bilix.app.feature.settings

import java.io.File
import com.android.bilix.app.core.store.HomeSettings
import com.android.bilix.app.core.store.resolveEffectiveHomeSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VisualEffectTogglePolicyTest {

    @Test
    fun `top bar blur no longer coordinates with top liquid glass`() {
        val result = resolveTopBarBlurToggleState(
            enableHeaderBlur = true
        )

        assertTrue(result.headerBlurEnabled)
    }

    @Test
    fun `bottom bar blur toggles alone after the liquid glass switch is removed`() {
        assertTrue(resolveBottomBarBlurToggleState(enableBottomBarBlur = true).bottomBarBlurEnabled)
        assertFalse(resolveBottomBarBlurToggleState(enableBottomBarBlur = false).bottomBarBlurEnabled)
    }

    @Test
    fun `android native preset preserves the bottom bar liquid glass choice`() {
        val enabled = resolveEffectiveHomeSettings(
            HomeSettings(isBottomBarLiquidGlassEnabled = true),
        )
        val disabled = resolveEffectiveHomeSettings(
            HomeSettings(
                isBottomBarLiquidGlassEnabled = false,
                androidNativeLiquidGlassEnabled = true
            ),
        )

        assertTrue(enabled.isBottomBarLiquidGlassEnabled)
        assertFalse(disabled.isBottomBarLiquidGlassEnabled)
    }

    @Test
    fun `animation settings no longer exposes per-surface liquid glass entries`() {
        val sourceFile = listOf(
            File("app/src/main/java/com/android/bilix/app/feature/settings/screen/AnimationSettingsScreen.kt"),
            File("src/main/java/com/android/bilix/app/feature/settings/screen/AnimationSettingsScreen.kt")
        ).firstOrNull { it.exists() }
        requireNotNull(sourceFile)
        val source = sourceFile.readText()

        assertFalse(source.contains("title = \"顶部标签栏液态玻璃\""))
        assertFalse(source.contains("toggleTopBarLiquidGlass"))
        assertFalse(source.contains("title = \"首页搜索框液态玻璃\""))
        assertFalse(source.contains("toggleHomeSearchLiquidGlass"))
        assertTrue(source.contains("顶部栏磨砂"))
        assertFalse(source.contains("title = \"底部导航栏液态玻璃\""))
    }

    @Test
    fun `bottom bar visual effects only persist blur after liquid glass keys are removed`() {
        val sourceFile = listOf(
            File("app/src/main/java/com/android/bilix/app/core/store/SettingsManager.kt"),
            File("src/main/java/com/android/bilix/app/core/store/SettingsManager.kt")
        ).firstOrNull { it.exists() }
        requireNotNull(sourceFile)
        val source = sourceFile.readText()

        assertTrue(source.contains("fun setBottomBarVisualEffects("))
        assertTrue(source.contains("preferences[KEY_BOTTOM_BAR_BLUR_ENABLED] = blurEnabled"))
        // 4 个分区液态玻璃键已删除：写入路径与读取回退都不该再出现在源码里。
        assertFalse(source.contains("KEY_BOTTOM_BAR_LIQUID_GLASS_ENABLED"))
        assertFalse(source.contains("KEY_TOP_BAR_LIQUID_GLASS_ENABLED"))
        assertFalse(source.contains("KEY_HOME_SEARCH_LIQUID_GLASS_ENABLED"))
        assertFalse(source.contains("KEY_LIQUID_GLASS_ENABLED"))
    }
}
