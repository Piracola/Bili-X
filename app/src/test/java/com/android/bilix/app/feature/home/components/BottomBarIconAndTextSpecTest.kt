package com.android.bilix.app.feature.home.components

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 底栏 docked「图标 + 文字」标签改用底栏专用紧凑规格，与浮动 dock 的共用规格解耦。 */
class BottomBarIconAndTextSpecTest {

    @Test
    fun `docked label uses the compact bottom bar cap`() {
        assertEquals(8.sp, resolveBottomBarIconAndTextLabelFontSize())
        // fontScale 超过 1.15 后按反比抵消，真正渲染的字号停在 8sp × 1.15。
        assertEquals(
            8f * 1.15f / 2f,
            resolveBottomBarIconAndTextLabelFontSize(fontScale = 2f).value,
            0.0001f
        )
    }

    @Test
    fun `docked label line height uses the same compact cap`() {
        assertEquals(10.sp, resolveBottomBarIconAndTextLabelLineHeight())
        assertEquals(
            10f * 1.15f / 2f,
            resolveBottomBarIconAndTextLabelLineHeight(fontScale = 2f).value,
            0.0001f
        )
    }

    @Test
    fun `docked label stays off the shared floating dock scale`() {
        // 底栏压到 70% 后不再与浮动 dock 共用规格一致 —— 共用函数还服务顶栏分栏与分区页。
        assertTrue(
            resolveBottomBarIconAndTextLabelFontSize() <
                resolveFloatingDockIconAndTextLabelFontSize(fontScale = 1f, typography = Typography())
        )
        assertTrue(
            resolveBottomBarIconAndTextLabelLineHeight() <
                resolveFloatingDockLabelLineHeight(showIcon = true, fontScale = 1f, typography = Typography())
        )
    }

    @Test
    fun `docked and floating bottom bar share the same compact scale`() {
        // 固定底栏与浮动全局底栏必须同一组紧凑规格，否则两条底栏字阶会分叉。
        assertEquals(
            resolveBottomBarDockIconAndTextLabelFontSize(),
            resolveBottomBarIconAndTextLabelFontSize()
        )
        assertEquals(
            resolveBottomBarDockIconAndTextLabelLineHeight(),
            resolveBottomBarIconAndTextLabelLineHeight()
        )
    }

    @Test
    fun `bottom bar icon follows the compact size`() {
        assertEquals(20.dp, resolveBottomBarIconAndTextIconSize())
    }

    @Test
    fun `compact scale only applies to plain icon and text items`() {
        // 普通「图标 + 文字」项走紧凑规格。
        assertTrue(
            resolveBottomBarCompactIconAndTextEnabled(
                showIcon = true,
                showText = true,
                skinIconPath = null,
                labelScrimAlpha = 0f,
            )
        )
        // 皮肤项有独立规格（图标 32dp / 标签 12sp），不走紧凑规格。
        assertFalse(
            resolveBottomBarCompactIconAndTextEnabled(
                showIcon = true,
                showText = true,
                skinIconPath = "/skin/icon.png",
                labelScrimAlpha = 0f,
            )
        )
        assertFalse(
            resolveBottomBarCompactIconAndTextEnabled(
                showIcon = true,
                showText = true,
                skinIconPath = null,
                labelScrimAlpha = 0.5f,
            )
        )
        // 仅图标 / 仅文字模式沿用各自规格，不走紧凑规格。
        assertFalse(
            resolveBottomBarCompactIconAndTextEnabled(
                showIcon = true,
                showText = false,
                skinIconPath = null,
                labelScrimAlpha = 0f,
            )
        )
        assertFalse(
            resolveBottomBarCompactIconAndTextEnabled(
                showIcon = false,
                showText = true,
                skinIconPath = null,
                labelScrimAlpha = 0f,
            )
        )
    }
}
