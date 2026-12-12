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
        assertEquals(11.sp, resolveBottomBarIconAndTextLabelFontSize())
        // fontScale 超过 1.15 后按反比抵消，真正渲染的字号停在 11sp × 1.15。
        assertEquals(
            11f * 1.15f / 2f,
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
    fun `docked label keeps its own compact line height`() {
        // 底栏用自己的规格，不与浮动 dock 共用字号函数：共用函数还服务顶栏分栏与分区页。
        // 字号与浮动 dock 一样大，行盒仍然更紧，槽位高度不会跟着字体漂移。
        assertEquals(11.sp, resolveBottomBarIconAndTextLabelFontSize())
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
        assertEquals(26.dp, resolveBottomBarIconAndTextIconSize())
    }

    @Test
    fun `capsule hugs the icon and label instead of the whole navigation slot`() {
        // 胶囊宽度 = 图标 + 左右各 10dp，明显窄于铺满整槽时的槽宽。
        assertEquals(46.dp, resolveBiliPaiBottomBarCapsuleWidth())
        // 装扮底栏有自己的图标/标签规格，胶囊维持铺满槽位的旧形态。
        assertEquals(null, resolveBiliPaiBottomBarCapsuleWidth(hasUiSkinDecoration = true))
        val slotWidth = resolveBiliPaiBottomBarItemSlotWidth(
            dockWidth = 353.dp,
            horizontalPadding = 12.dp,
            itemCount = 5,
        )
        assertTrue(resolveBiliPaiBottomBarCapsuleWidth()!! < slotWidth)
    }

    @Test
    fun `enlarged icon and label still fit the 40dp shell and its capsule`() {
        val shellHeight = resolveBiliPaiBottomBarDockHeight(searchExpanded = false)
        val capsuleHeight = resolveBiliPaiBottomBarIndicatorHeight(
            shellHeight,
            resolveBottomBarIconAndTextContentHeight(),
        )
        // 图标 + 图文间距 + 标签字号 = 墨迹高度：胶囊按它留，内容正好填满胶囊而不是溢出。
        val contentHeight = resolveBottomBarIconAndTextContentHeight()
        assertEquals(capsuleHeight.value, contentHeight.value, 0.01f)
        // 图文间距归零：26dp 图标加 10sp 行盒已经占满 37dp 胶囊，再留 1dp 就把文字挤出去。
        assertEquals(0.dp, resolveBottomBarIconAndTextSpacing())
        // 玻璃路径的捕获层高度就是胶囊高度，内容盒不能再被内边距压缩，
        // 否则图标顶部会被胶囊圆角裁掉。
        assertEquals(0.dp, resolveBiliPaiBottomBarContentVerticalPadding())
        // 胶囊仍小于壳高，壳高维持 40dp 不变。
        assertEquals(40.dp, shellHeight)
        assertTrue(capsuleHeight < shellHeight)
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
