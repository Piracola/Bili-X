package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class HomeTopTabColorPolicyTest {
    @Test
    fun nativeSelectionKeepsReadableForegroundWhenShellIsTranslucent() {
        // 分栏选中文字沿用底栏的「可读前景」策略：底色过透时强调色会被换成可读色。
        val accent = Color(0xFF007AFF)
        val translucentShell = Color(0xFF808080).copy(alpha = 0.08f)
        assertNotEquals(accent, resolveReadableBottomBarSkinForeground(accent, translucentShell))
    }

    @Test
    fun selectedLabelFollowsThemeAccentOutsideSkinHeader() {
        // 用户 2026-12-11 拍板：分栏选中文字用 app 内主题色，由「主题颜色来源」设置项决定。
        val accent = Color(0xFFFB7299)
        assertEquals(
            accent,
            resolveHomeTopTabSelectedContentColor(
                skinPlainStyle = false,
                skinPlainContentColor = null,
                neutralFallbackColor = Color(0xFF111111),
                themeAccentColor = accent,
            )
        )
    }

    @Test
    fun selectedLabelKeepsSkinContentColorOnIllustratedSkinHeader() {
        val skinContent = Color(0xFF00AA00)
        assertEquals(
            skinContent,
            resolveHomeTopTabSelectedContentColor(
                skinPlainStyle = true,
                skinPlainContentColor = skinContent,
                neutralFallbackColor = Color(0xFF111111),
                themeAccentColor = Color(0xFFFB7299),
            )
        )
    }

    @Test
    fun selectedLabelFallsBackToNeutralWhenSkinContentColorMissing() {
        val neutral = Color(0xFF111111)
        assertEquals(
            neutral,
            resolveHomeTopTabSelectedContentColor(
                skinPlainStyle = true,
                skinPlainContentColor = null,
                neutralFallbackColor = neutral,
                themeAccentColor = Color(0xFFFB7299),
            )
        )
    }
}
