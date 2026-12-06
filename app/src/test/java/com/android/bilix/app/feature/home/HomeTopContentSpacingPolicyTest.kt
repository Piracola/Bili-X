package com.android.bilix.app.feature.home

import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.theme.AppUiStyle
import com.android.bilix.app.feature.home.components.resolveTopTabLabelLineHeightSp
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
        assertEquals(
            HomeTopSearchRowMetrics(0.dp, 0.dp),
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


    @Test
    fun `reserved tab height no longer double subtracts under the labels`() {
        // 页面占位与可见行同源后，不再从内容 padding 里重复扣高度。
        assertEquals(0.dp, resolveHomeTabsToContentTighteningDp(
            AppUiStyle.MATERIAL3, liquidGlassEnabled = false, compactPlainHeader = true,
        ))
        assertEquals(12.dp, resolveHomeTabsToContentTighteningDp(AppUiStyle.MATERIAL3, liquidGlassEnabled = false))
        assertEquals(6.dp, resolveHomeTopPanelInnerPadding(10.dp, compactPlainHeader = true))
        assertEquals(10.dp, resolveHomeTopPanelInnerPadding(10.dp, compactPlainHeader = false))
        assertEquals(0.dp, resolveHomeTabsToContentTighteningDp(AppUiStyle.MATERIAL3, liquidGlassEnabled = true))
        assertEquals(0.dp, resolveHomeTabsToContentTighteningDp(AppUiStyle.MIUIX, liquidGlassEnabled = false))
        assertEquals(0.dp, resolveHomeTabsToContentTighteningDp(AppUiStyle.MIUIX, liquidGlassEnabled = true))
    }

    @Test
    fun `plain underline tab row reserves the rendered label height`() {
        assertEquals(32.dp, resolveHomeTopUnderlineTabRowHeight(labelMode = 2, fontScale = 1f))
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

    @Test
    fun `plain md3 and miuix headers reserve the underline row height`() {
        for (uiStyle in listOf(AppUiStyle.MATERIAL3, AppUiStyle.MIUIX)) {
            assertTrue(
                shouldReserveUnderlineHomeTopTabRowHeight(
                    uiStyle = uiStyle,
                    liquidGlassEnabled = false,
                    bottomBarFloating = false,
                )
            )
            assertFalse(
                shouldReserveUnderlineHomeTopTabRowHeight(
                    uiStyle = uiStyle,
                    liquidGlassEnabled = false,
                    bottomBarFloating = false,
                    illustratedHeader = true,
                )
            )
            assertFalse(shouldReserveUnderlineHomeTopTabRowHeight(
                uiStyle = uiStyle,
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                compactWindow = false,
            ))
            assertFalse(
                shouldReserveUnderlineHomeTopTabRowHeight(
                    uiStyle = uiStyle,
                    liquidGlassEnabled = true,
                    bottomBarFloating = false,
                )
            )
            assertFalse(
                shouldReserveUnderlineHomeTopTabRowHeight(
                    uiStyle = uiStyle,
                    liquidGlassEnabled = false,
                    bottomBarFloating = true,
                )
            )
        }
        // Material 3 的搜索入口条件不影响收紧。
        assertTrue(
            shouldReserveUnderlineHomeTopTabRowHeight(
                uiStyle = AppUiStyle.MATERIAL3,
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                searchLiquidGlassEnabled = true,
                skinSearchCapsule = true,
            )
        )
        // Miuix 收紧会用自绘胶囊替换原生搜索框，液态玻璃与皮肤胶囊入口保持原样。
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                uiStyle = AppUiStyle.MIUIX,
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                searchLiquidGlassEnabled = true,
            )
        )
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                uiStyle = AppUiStyle.MIUIX,
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                skinSearchCapsule = true,
            )
        )
        assertFalse(
            shouldReserveUnderlineHomeTopTabRowHeight(
                uiStyle = AppUiStyle.MIUIX,
                liquidGlassEnabled = false,
                bottomBarFloating = false,
                searchLiquidGlassEnabled = true,
                skinSearchCapsule = true,
            )
        )
    }
    @Test
    fun `tab row hosting avatar and settings keeps the 48dp touch floor`() {
        assertEquals(48.dp, resolveHomeTopTabRowHeightHostingActions(32.dp, topActionsBesideTabs = true))
        assertEquals(32.dp, resolveHomeTopTabRowHeightHostingActions(32.dp, topActionsBesideTabs = false))
        // 更高的分类行不被压缩。
        assertEquals(64.dp, resolveHomeTopTabRowHeightHostingActions(64.dp, topActionsBesideTabs = true))
        // 紧凑平面行本身只有 32dp，承载头像/设置时抬到点击区下限。
        assertEquals(
            48.dp,
            resolveHomeTopTabRowHeightHostingActions(
                resolveHomeTopUnderlineTabRowHeight(labelMode = 2, fontScale = 1f),
                topActionsBesideTabs = true,
            ),
        )
    }

    @Test
    fun `plain underline tab row never clips the label at a large font scale`() {
        for (labelMode in listOf(0, 2)) {
            for (fontScale in listOf(1f, 1.3f, 2f)) {
                val labelHeight = (resolveTopTabLabelLineHeightSp(labelMode) * fontScale).dp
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
