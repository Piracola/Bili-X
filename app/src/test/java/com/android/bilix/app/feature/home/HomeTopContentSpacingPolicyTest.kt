package com.android.bilix.app.feature.home

import androidx.compose.ui.unit.dp
import com.android.bilix.app.feature.home.components.resolveHomeTopTabLabelLineHeightSp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeTopContentSpacingPolicyTest {
    @Test
    fun scrollDistanceMatchesSearchVisibilityAndHiddenTabs() {
        assertEquals(59.dp, resolveHomeTopSearchScrollDistance(48.dp, 6.dp, 5.dp, false))
        assertEquals(53.dp, resolveHomeTopSearchScrollDistance(48.dp, 6.dp, 5.dp, true))
        // 顶部搜索已迁到底栏时，旧的额外间距不再留下空收起区段。
        assertEquals(0.dp, resolveHomeTopSearchScrollDistance(0.dp, 0.dp, 5.dp, false))
    }

    @Test
    fun bottomBarSearchRemovesTheHiddenTopSearchReservation() {
        // 搜索移到底栏：搜索行不占高度，间距改落在分栏行上方。
        assertEquals(
            HomeTopSearchRowMetrics(0.dp, 6.dp),
            resolveHomeTopSearchRowMetrics(
                configuredHeight = 48.dp,
                configuredTabsSpacing = 6.dp,
                bottomBarSearchEnabled = true,
                hideTopTabs = false,
            ),
        )
    }

    @Test
    fun hiddenTopTabsReserveAvatarAndSettingsWithoutSearchSpacing() {
        assertEquals(
            HomeTopSearchRowMetrics(48.dp, 0.dp),
            resolveHomeTopSearchRowMetrics(
                configuredHeight = 48.dp,
                configuredTabsSpacing = 6.dp,
                bottomBarSearchEnabled = true,
                hideTopTabs = true,
            ),
        )
    }

    @Test
    fun controlsReservationCoversEverySearchAndTabsSwitchCombination() {
        for (bottomSearch in listOf(false, true)) {
            for (keepSearch in listOf(false, true)) {
                for (hideTabs in listOf(false, true)) {
                    val expected = if (!bottomSearch || keepSearch) {
                        HomeTopSearchRowMetrics(48.dp, 6.dp)
                    } else if (hideTabs) {
                        HomeTopSearchRowMetrics(48.dp, 0.dp)
                    } else HomeTopSearchRowMetrics(0.dp, 0.dp)
                    assertEquals(
                        expected,
                        resolveHomeTopSearchRowMetrics(48.dp, 6.dp, bottomSearch, hideTabs, keepSearch),
                    )
                }
            }
        }
    }

    @Test
    fun topSearchReservationRemainsWhenBottomBarSearchIsDisabled() {
        assertEquals(
            HomeTopSearchRowMetrics(48.dp, 6.dp),
            resolveHomeTopSearchRowMetrics(
                configuredHeight = 48.dp,
                configuredTabsSpacing = 6.dp,
                bottomBarSearchEnabled = false,
                hideTopTabs = false,
            ),
        )
    }


    // 折叠后顶栏到内容的收紧距离已随 uiStyle 分叉一起删除，只保留内边距契约。
    @Test
    fun `compact plain header trims the panel inner padding`() {
        assertEquals(4.dp, resolveHomeTopPanelInnerPadding(10.dp, compactPlainHeader = true))
        assertEquals(10.dp, resolveHomeTopPanelInnerPadding(10.dp, compactPlainHeader = false))
    }

    @Test
    fun `plain underline tab row reserves the rendered label height`() {
        // 纯文字档：16sp 文字行盒 22dp + 上下各 4dp = 30dp（用户 2026-12-12：分栏往上提、文字放大）。
        assertEquals(30.dp, resolveHomeTopUnderlineTabRowHeight(labelMode = 2, fontScale = 1f))
        assertEquals(32.dp, resolveHomeTopUnderlineTabRowHeight(labelMode = 1, fontScale = 1f))
        // 图文模式仍沿用 48dp 行高。
        assertEquals(48.dp, resolveHomeTopUnderlineTabRowHeight(labelMode = 0, fontScale = 1f))
    }

    @Test
    fun `plain underline tab row grows with the system font scale`() {
        val normal = resolveHomeTopUnderlineTabRowHeight(labelMode = 2, fontScale = 1f)
        val large = resolveHomeTopUnderlineTabRowHeight(labelMode = 2, fontScale = 1.3f)
        val huge = resolveHomeTopUnderlineTabRowHeight(labelMode = 2, fontScale = 2f)

        assertTrue(large > normal)
        assertTrue(huge >= 48.dp)
        assertTrue(huge > large)
        assertTrue(resolveHomeTopUnderlineTabRowHeight(labelMode = 0, fontScale = 1.3f) > 48.dp)
        assertTrue(resolveHomeTopUnderlineTabRowHeight(labelMode = 0, fontScale = 2f) > huge)
        assertEquals(32.dp, resolveHomeTopUnderlineTabRowHeight(labelMode = 1, fontScale = 2f))
    }

    // 折叠后行高预留不再按 uiStyle 分叉，只剩单一路径。
    @Test
    fun `plain headers reserve the underline row height`() {
        assertTrue(
            shouldReserveUnderlineHomeTopTabRowHeight(
                liquidGlassEnabled = false,
                bottomBarFloating = false,
            )
        )
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                illustratedHeader = true,
            )
        )
        assertFalse(shouldReserveUnderlineHomeTopTabRowHeight(
            liquidGlassEnabled = false,
            bottomBarFloating = false,
            compactWindow = false,
        ))
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                liquidGlassEnabled = true,
                bottomBarFloating = false,
            )
        )
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                liquidGlassEnabled = false,
                bottomBarFloating = true,
            )
        )
        // 自绘胶囊会替换原生搜索框，因此不再预留原生行高。
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                searchLiquidGlassEnabled = true,
            )
        )
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                skinSearchCapsule = true,
            )
        )
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                searchLiquidGlassEnabled = true,
                skinSearchCapsule = true,
            )
        )
    }
    @Test
    fun `tab row hosting avatar and settings keeps the category row height in the plain row`() {
        // 默认平面档：承载头像/设置时行高跟随分类行，不再为 48dp 点击区下限让位。
        assertEquals(
            32.dp,
            resolveHomeTopTabRowHeightHostingActions(
                32.dp,
                topActionsBesideTabs = true,
                compactPlainRow = true,
            ),
        )
        assertEquals(
            32.dp,
            resolveHomeTopTabRowHeightHostingActions(32.dp, topActionsBesideTabs = false),
        )
        // 更高的分类行不被压缩。
        assertEquals(
            64.dp,
            resolveHomeTopTabRowHeightHostingActions(
                64.dp,
                topActionsBesideTabs = true,
                compactPlainRow = true,
            ),
        )
        // 紧凑平面行是 30dp，承载头像/设置时仍是 30dp，与默认档一致。
        assertEquals(
            30.dp,
            resolveHomeTopTabRowHeightHostingActions(
                resolveHomeTopUnderlineTabRowHeight(labelMode = 2, fontScale = 1f),
                topActionsBesideTabs = true,
                compactPlainRow = true,
            ),
        )
        // 玻璃/胶囊档有自己的 Dock 壳高，仍保留下限。
        assertEquals(
            48.dp,
            resolveHomeTopTabRowHeightHostingActions(
                36.dp,
                topActionsBesideTabs = true,
                compactPlainRow = false,
            ),
        )
    }

    @Test
    fun `avatar and settings beside tabs keep a compact visual size inside the row`() {
        // 可见图形塞进 30dp 行高并留 1dp 余量；点击框与行高同尺寸，不越出该行。
        assertEquals(28.dp, resolveHomeTopEdgeControlBesideTabsVisualSize())
    }

    @Test
    fun `plain underline tab row never clips the label at a large font scale`() {
        for (labelMode in listOf(0, 2)) {
            for (fontScale in listOf(1f, 1.3f, 2f)) {
                val labelHeight = (resolveHomeTopTabLabelLineHeightSp(labelMode) * fontScale).dp
                assertTrue(
                    resolveHomeTopUnderlineTabRowHeight(labelMode, fontScale) >= labelHeight,
                    "labelMode=$labelMode fontScale=$fontScale",
                )
            }
        }
    }
    @Test
    fun `compact visuals keep their original visible gap inside a larger touch target`() {
        assertEquals(0.dp, resolveHomeTopEdgeControlVisualGapDp(8.dp, touchSize = 48.dp, visualSize = 32.dp))
        assertEquals(0.dp, resolveHomeTopEdgeControlVisualGapDp(6.dp, touchSize = 48.dp, visualSize = 32.dp))
        assertEquals(4.dp, resolveHomeTopEdgeControlVisualGapDp(8.dp, touchSize = 40.dp, visualSize = 32.dp))
        assertEquals(8.dp, resolveHomeTopEdgeControlVisualGapDp(8.dp, touchSize = 48.dp, visualSize = 48.dp))
    }
}
