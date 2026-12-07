package com.android.bilix.app.feature.home.components

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

/** 底栏 docked「图标 + 文字」标签与浮动 dock 共用同一组字阶函数与 1.15 封顶。 */
class BottomBarIconAndTextSpecTest {

    @Test
    fun `docked label follows labelSmall with the dock cap`() {
        assertEquals(11.sp, resolveBottomBarIconAndTextLabelFontSize())
        assertEquals(11.sp, resolveBottomBarIconAndTextLabelFontSize(typography = Typography()))
        // fontScale 超过 1.15 后按反比抵消，真正渲染的字号停在 11sp × 1.15。
        assertEquals(
            11f * 1.15f / 2f,
            resolveBottomBarIconAndTextLabelFontSize(fontScale = 2f).value,
            0.0001f
        )
    }

    @Test
    fun `docked label line height follows the same cap`() {
        assertEquals(14.sp, resolveBottomBarIconAndTextLabelLineHeight())
        assertEquals(16.sp, resolveBottomBarIconAndTextLabelLineHeight(typography = Typography()))
        assertEquals(
            14f * 1.15f / 2f,
            resolveBottomBarIconAndTextLabelLineHeight(fontScale = 2f).value,
            0.0001f
        )
    }

    @Test
    fun `docked label stays identical to the floating dock label`() {
        assertEquals(
            resolveFloatingDockIconAndTextLabelFontSize(fontScale = 2f, typography = Typography()),
            resolveBottomBarIconAndTextLabelFontSize(fontScale = 2f, typography = Typography())
        )
        assertEquals(
            resolveFloatingDockLabelLineHeight(showIcon = true, fontScale = 2f, typography = Typography()),
            resolveBottomBarIconAndTextLabelLineHeight(fontScale = 2f, typography = Typography())
        )
    }
}
