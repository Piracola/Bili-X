package com.android.bilix.app.feature.home.components.cards

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 封面叠字的字号封顶与宽度换算（首页 / 动态页 / 空间页共用的纯函数）。 */
class CoverOverlayTextStyleTest {

    @Test
    fun `default font scale keeps the label size unchanged`() {
        assertEquals(11f, resolveCoverOverlayFontSizeSp(11f, 1f), 0.0001f)
        assertEquals(11f, resolveCoverOverlayRenderedFontSp(11f, 1f), 0.0001f)
        assertEquals(1f, resolveCoverOverlayWidthScale(1f), 0.0001f)
    }

    @Test
    fun `size stops growing at the 1_15 cap`() {
        // 下发的 sp 值按反比抵消，真正渲染的字号停在 11sp × 1.15。
        assertEquals(11f * 1.15f / 2f, resolveCoverOverlayFontSizeSp(11f, 2f), 0.0001f)
        assertEquals(11f * 1.15f, resolveCoverOverlayRenderedFontSp(11f, 2f), 0.0001f)
        assertEquals(1.15f, resolveCoverOverlayWidthScale(2f), 0.0001f)
    }

    @Test
    fun `width scale follows the capped size and never exceeds the cap`() {
        assertTrue(resolveCoverOverlayWidthScale(1.15f) > resolveCoverOverlayWidthScale(1f))
        assertEquals(
            resolveCoverOverlayWidthScale(1.15f),
            resolveCoverOverlayWidthScale(3f),
            0.0001f
        )
    }

    @Test
    fun `text style caps font size and line height together`() {
        val base = TextStyle(fontSize = 11.sp, lineHeight = 16.sp)
        val capped = resolveCoverOverlayTextStyle(base, 2f)

        assertEquals(11f * 1.15f / 2f, capped.fontSize.value, 0.0001f)
        assertEquals(16f * 1.15f / 2f, capped.lineHeight.value, 0.0001f)
        // 未指定字号的样式原样返回，避免把其它角色悄悄改成 0sp。
        assertEquals(TextStyle(), resolveCoverOverlayTextStyle(TextStyle(), 2f))
    }
}
