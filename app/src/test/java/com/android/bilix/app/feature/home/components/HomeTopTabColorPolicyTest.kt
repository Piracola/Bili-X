package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertNotEquals

class HomeTopTabColorPolicyTest {
    @Test
    fun nativeSelectionKeepsReadableForegroundWhenShellIsTranslucent() {
        // 分栏选中文字沿用底栏的「可读前景」策略：底色过透时强调色会被换成可读色。
        val accent = Color(0xFF007AFF)
        val translucentShell = Color(0xFF808080).copy(alpha = 0.08f)
        assertNotEquals(accent, resolveReadableBottomBarSkinForeground(accent, translucentShell))
    }
}
