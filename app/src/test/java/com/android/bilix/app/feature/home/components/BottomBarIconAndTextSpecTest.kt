package com.android.bilix.app.feature.home.components

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.Dp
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
        // 物理尺寸有绝对上限 11dp：系统字体放大到 2 倍时，真正渲染的字号仍是 11dp。
        assertEquals(
            11f / 2f,
            resolveBottomBarIconAndTextLabelFontSize(fontScale = 2f).value,
            0.0001f
        )
        assertEquals(
            11f / 3f,
            resolveBottomBarIconAndTextLabelFontSize(fontScale = 3f).value,
            0.0001f
        )
    }

    @Test
    fun `docked label line height uses the same compact cap`() {
        // 行盒与字号同值：11sp 基准，物理上限 11dp，大字体下不再变高。
        assertEquals(11.sp, resolveBottomBarIconAndTextLabelLineHeight())
        assertEquals(
            11f / 2f,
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
        assertEquals(25.dp, resolveBottomBarIconAndTextIconSize())
    }

    @Test
    fun `capsule hugs the icon and label instead of the whole navigation slot`() {
        // 胶囊宽度保持基线 44dp（24dp 图标 + 左右各 10dp）：图标放大后背景板不跟着长。
        assertEquals(44.dp, resolveBiliPaiBottomBarCapsuleWidth())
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
    fun `enlarged icon and label still fit the 40dp shell`() {
        val shellHeight = resolveBiliPaiBottomBarDockHeight(searchExpanded = false)
        // 胶囊高度只由壳高决定：40dp 壳 → 35dp 胶囊，与基线一致。
        val capsuleHeight = resolveBiliPaiBottomBarIndicatorHeight(shellHeight)
        // 布局占位 = 图标 + 图文间距 + 标签行盒：25 + 0 + 11 = 36dp。
        // 胶囊仍是基线的 35dp：多出的 1dp 是标签行盒下方的字形留白，字形墨迹落在胶囊内。
        val contentHeight = bottomBarIconAndTextContentHeight()
        assertEquals(36f, contentHeight.value, 0.01f)
        assertTrue(contentHeight <= shellHeight)
        // 图文间距归零：再留 1dp 就把标签挤出胶囊。
        assertEquals(0.dp, resolveBottomBarIconAndTextSpacing())
        // 玻璃路径的捕获层高度就是胶囊高度，内容盒不能再被内边距压缩，
        // 否则图标顶部会被胶囊圆角裁掉。
        assertEquals(0.dp, resolveBiliPaiBottomBarContentVerticalPadding())
        // 胶囊仍小于壳高，壳高维持 40dp 不变。
        assertEquals(40.dp, shellHeight)
        assertTrue(capsuleHeight < shellHeight)
    }

    @Test
    fun `content never outgrows the shell at any font scale`() {
        // 底栏是固定高度布局：系统字体再大，内容也不能高过 40dp 的外壳。
        val shellHeight = resolveBiliPaiBottomBarDockHeight(searchExpanded = false)
        for (fontScale in listOf(0.85f, 1f, 1.15f, 1.5f, 2f, 3f)) {
            val contentHeight = bottomBarIconAndTextContentHeight(fontScale)
            assertTrue(
                contentHeight <= shellHeight,
                "fontScale=$fontScale 时内容 $contentHeight 超出外壳 $shellHeight",
            )
        }
    }

    @Test
    fun `label line box is never shorter than the font size`() {
        // Compose 的 Mode.Tight 在行高小于字体度量时会把字形裁掉，
        // 所以行高必须不小于字号，否则字会被削顶削底。
        for (fontScale in listOf(0.85f, 1f, 1.15f, 1.5f, 2f, 3f)) {
            val fontSize = resolveBottomBarIconAndTextLabelFontSize(fontScale)
            val lineHeight = resolveBottomBarIconAndTextLabelLineHeight(fontScale)
            assertTrue(
                lineHeight.value >= fontSize.value - 0.0001f,
                "fontScale=$fontScale 时行盒 $lineHeight 小于字号 $fontSize",
            )
        }
    }

    /** 底栏「图标 + 文字」栈的布局占位高度：图标 + 图文间距 + 标签行盒。 */
    private fun bottomBarIconAndTextContentHeight(fontScale: Float = 1f): Dp {
        val labelLineHeightDp = resolveBottomBarIconAndTextLabelLineHeight(fontScale).value * fontScale
        return resolveBottomBarIconAndTextIconSize() +
            resolveBottomBarIconAndTextSpacing() +
            labelLineHeightDp.dp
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
