package com.android.bilix.app.feature.home.components

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 底栏 docked「图标 + 文字」标签改用底栏专用紧凑规格，与浮动 dock 的共用规格解耦。 */
class BottomBarIconAndTextSpecTest {

    @Test
    fun `docked label uses the compact bottom bar cap`() {
        assertEquals(8.sp, resolveBottomBarIconAndTextLabelFontSize())
        assertEquals(8.sp, resolveBottomBarIconAndTextLabelFontSize(typography = Typography()))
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
        assertEquals(10.sp, resolveBottomBarIconAndTextLabelLineHeight(typography = Typography()))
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
}
