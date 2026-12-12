package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.resolveAppTopChromePolicy
import com.android.bilix.app.feature.home.resolveEffectiveHomeTopChromeHeight
import com.android.bilix.app.feature.home.resolveHomeTopPanelInnerPadding
import com.android.bilix.app.feature.home.resolveHomeTopSearchRowMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTopBarMaterialPolicyTest {
    @Test
    fun `top bar background follows the liquid glass quality`() {
        assertEquals(
            HomeTopChromeRenderMode.LIQUID_GLASS_BACKDROP,
            resolveHomeTopBarBackgroundRenderMode(
                materialMode = TopTabMaterialMode.LIQUID_GLASS,
                isGlassSupported = true,
                hasBackdrop = true,
                hasHazeState = true,
            )
        )
        assertEquals(
            HomeTopChromeRenderMode.LIQUID_GLASS_HAZE,
            resolveHomeTopBarBackgroundRenderMode(
                materialMode = TopTabMaterialMode.LIQUID_GLASS,
                isGlassSupported = true,
                hasBackdrop = false,
                hasHazeState = true,
            )
        )
    }

    @Test
    fun `top bar background follows the frosted and solid qualities`() {
        assertEquals(
            HomeTopChromeRenderMode.BLUR,
            resolveHomeTopBarBackgroundRenderMode(
                materialMode = TopTabMaterialMode.BLUR,
                isGlassSupported = true,
                hasBackdrop = true,
                hasHazeState = true,
            )
        )
        assertEquals(
            HomeTopChromeRenderMode.PLAIN,
            resolveHomeTopBarBackgroundRenderMode(
                materialMode = TopTabMaterialMode.PLAIN,
                isGlassSupported = true,
                hasBackdrop = true,
                hasHazeState = true,
            )
        )
    }

    @Test
    fun `solid top bar background stays opaque`() {
        val solid = resolveHomeTopBarBackgroundSurfaceColor(
            baseColor = Color(0xFFF3F3F3),
            renderMode = HomeTopChromeRenderMode.PLAIN,
            blurAvailable = true,
        )

        assertEquals(1f, solid.alpha, 0.0001f)
    }

    @Test
    fun `frosted top bar background only dims while blur is available`() {
        val frosted = resolveHomeTopBarBackgroundSurfaceColor(
            baseColor = Color(0xFFF3F3F3),
            renderMode = HomeTopChromeRenderMode.BLUR,
            blurAvailable = true,
        )
        val frostedWithoutBackdrop = resolveHomeTopBarBackgroundSurfaceColor(
            baseColor = Color(0xFFF3F3F3),
            renderMode = HomeTopChromeRenderMode.BLUR,
            blurAvailable = false,
        )

        assertTrue(frosted.alpha > 0f)
        assertTrue(frosted.alpha < 1f)
        assertEquals(1f, frostedWithoutBackdrop.alpha, 0.0001f)
    }

    @Test
    fun `liquid glass top bar background keeps the glass surface`() {
        assertEquals(
            Color.Transparent,
            resolveHomeTopBarBackgroundSurfaceColor(
                baseColor = Color(0xFFF3F3F3),
                renderMode = HomeTopChromeRenderMode.LIQUID_GLASS_BACKDROP,
                blurAvailable = true,
            )
        )
    }

    @Test
    fun `solid top bar still reserves the whole top bar background`() {
        val layout = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 48.dp,
            tabRowHeight = 56.dp,
            searchToTabsSpacing = 4.dp,
            renderMode = HomeTopChromeRenderMode.PLAIN,
            alwaysReserveBackground = true,
        )

        assertEquals(152.dp, layout.blurHeight)
    }

    @Test
    fun `panel vertical inset keeps the top bar background under the tab dock`() {
        val withoutInset = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 48.dp,
            tabRowHeight = 32.dp,
            searchToTabsSpacing = 4.dp,
            renderMode = HomeTopChromeRenderMode.PLAIN,
            alwaysReserveBackground = true,
        )
        val withInset = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 48.dp,
            tabRowHeight = 32.dp,
            searchToTabsSpacing = 4.dp,
            renderMode = HomeTopChromeRenderMode.PLAIN,
            alwaysReserveBackground = true,
            panelVerticalInset = 4.dp,
        )

        // 面板留白加在搜索行上方与分栏行下方：衬底跟着长，分栏行才不会探出衬底。
        assertEquals(withoutInset.blurHeight + 8.dp, withInset.blurHeight)
        assertEquals(withoutInset.tabTop + 4.dp, withInset.tabTop)
    }

    @Test
    fun `reserved chrome height matches the top bar background with panel inset`() {
        val inset = 4.dp
        val layout = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 48.dp,
            tabRowHeight = 32.dp,
            searchToTabsSpacing = 4.dp,
            renderMode = HomeTopChromeRenderMode.PLAIN,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
        )
        val reserved = resolveEffectiveHomeTopChromeHeight(
            hideTopTabs = false,
            useUnifiedPanel = true,
            searchBarHeight = 48.dp,
            tabRowHeight = 32.dp,
            unifiedPanelInnerPadding = inset,
            searchToTabsSpacing = 4.dp,
        )

        // 列表预留的顶栏高度必须等于实际画出的衬底高度：否则分栏行与内容之间会切出台阶。
        assertEquals(44.dp + reserved, layout.blurHeight)
    }

    @Test
    fun `top bar background and list reservation share the preset panel inset`() {
        val preset = resolveHomeTopPresetStyle(resolveAppTopChromePolicy(), labelMode = 2)
        val inset = resolveHomeTopPanelInnerPadding(
            configuredPadding = preset.unifiedPanelInnerPadding,
            compactPlainHeader = true,
        )
        val layout = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 48.dp,
            tabRowHeight = 32.dp,
            searchToTabsSpacing = preset.searchToTabsSpacing,
            renderMode = HomeTopChromeRenderMode.PLAIN,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
        )
        val reserved = resolveEffectiveHomeTopChromeHeight(
            hideTopTabs = false,
            useUnifiedPanel = preset.useUnifiedPanel,
            searchBarHeight = 48.dp,
            tabRowHeight = 32.dp,
            unifiedPanelInnerPadding = inset,
            searchToTabsSpacing = preset.searchToTabsSpacing,
        )

        // 两侧必须读同一个留白值：衬底与列表预留一旦分叉就会切出台阶。
        assertEquals(44.dp + reserved, layout.blurHeight)
    }

    /** 顶栏留白收紧后的固定口径：分栏行上下各 2dp，搜索行与分栏行之间不留空档。 */
    @Test
    fun `home top panel padding is tightened`() {
        val preset = resolveHomeTopPresetStyle(resolveAppTopChromePolicy(), labelMode = 2)

        assertEquals(0.dp, preset.searchToTabsSpacing)
        assertEquals(2.dp, preset.unifiedPanelInnerPadding)
        assertEquals(
            2.dp,
            resolveHomeTopPanelInnerPadding(preset.unifiedPanelInnerPadding, compactPlainHeader = true)
        )
    }

    /** 展开态：衬底高度与列表预留必须一致，否则滚动后分栏行切出台阶。 */
    @Test
    fun `expanded top chrome height matches the list reservation`() {
        val preset = resolveHomeTopPresetStyle(resolveAppTopChromePolicy(), labelMode = 2)
        val inset = resolveHomeTopPanelInnerPadding(preset.unifiedPanelInnerPadding, compactPlainHeader = true)
        val layout = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 44.dp,
            tabRowHeight = 30.dp,
            searchToTabsSpacing = preset.searchToTabsSpacing,
            renderMode = HomeTopChromeRenderMode.BLUR,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
        )
        val reserved = resolveEffectiveHomeTopChromeHeight(
            hideTopTabs = false,
            useUnifiedPanel = preset.useUnifiedPanel,
            searchBarHeight = 44.dp,
            tabRowHeight = 30.dp,
            unifiedPanelInnerPadding = inset,
            searchToTabsSpacing = preset.searchToTabsSpacing,
        )

        assertEquals(44.dp + reserved, layout.blurHeight)
        // 状态栏 + 面板留白 + 搜索行 + 分栏行 + 面板留白。
        assertEquals(44.dp + 2.dp + 44.dp + 30.dp + 2.dp, layout.blurHeight)
    }

    /** 收起态：搜索行收起后只剩分栏行与上下留白，占位与材质层同口径。 */
    @Test
    fun `collapsed top chrome height keeps the same padding contract`() {
        val preset = resolveHomeTopPresetStyle(resolveAppTopChromePolicy(), labelMode = 2)
        val inset = resolveHomeTopPanelInnerPadding(preset.unifiedPanelInnerPadding, compactPlainHeader = true)
        val layout = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 0.dp,
            tabRowHeight = 30.dp,
            searchToTabsSpacing = preset.searchToTabsSpacing,
            renderMode = HomeTopChromeRenderMode.BLUR,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
        )

        assertEquals(44.dp + 2.dp + 30.dp + 2.dp, layout.blurHeight)
    }

    /** 搜索移到底栏：顶栏没有搜索行，间距落在分栏行上方，衬底与预留仍同口径。 */
    @Test
    fun `search moved to bottom bar keeps the chrome height in sync`() {
        val preset = resolveHomeTopPresetStyle(resolveAppTopChromePolicy(), labelMode = 2)
        val inset = resolveHomeTopPanelInnerPadding(preset.unifiedPanelInnerPadding, compactPlainHeader = true)
        val layout = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 0.dp,
            tabRowHeight = 30.dp,
            searchToTabsSpacing = preset.searchToTabsSpacing,
            renderMode = HomeTopChromeRenderMode.BLUR,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
            searchRowAbsent = true,
        )
        val metrics = resolveHomeTopSearchRowMetrics(
            configuredHeight = 44.dp,
            configuredTabsSpacing = preset.searchToTabsSpacing,
            bottomBarSearchEnabled = true,
            hideTopTabs = false,
        )

        assertEquals(0.dp, metrics.height)
        assertEquals(0.dp, metrics.tabsSpacing)
        assertEquals(44.dp + 2.dp + 30.dp + 2.dp, layout.blurHeight)
    }

    /** 收起态画的是同一份材质：收起只改高度，材质层仍按同一档位铺满整块顶栏背景。 */
    @Test
    fun `collapsed top chrome keeps the material tier background`() {
        val preset = resolveHomeTopPresetStyle(resolveAppTopChromePolicy(), labelMode = 2)
        val inset = resolveHomeTopPanelInnerPadding(preset.unifiedPanelInnerPadding, compactPlainHeader = true)
        val expanded = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 44.dp,
            tabRowHeight = 30.dp,
            searchToTabsSpacing = preset.searchToTabsSpacing,
            renderMode = HomeTopChromeRenderMode.BLUR,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
        )
        val collapsed = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 0.dp,
            tabRowHeight = 30.dp,
            searchToTabsSpacing = preset.searchToTabsSpacing,
            renderMode = HomeTopChromeRenderMode.BLUR,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
        )

        // 收起只是把搜索行的高度收掉，衬底仍覆盖状态栏 + 分栏行 + 上下留白。
        assertEquals(44.dp + 2.dp + 30.dp + 2.dp, collapsed.blurHeight)
        assertTrue(collapsed.blurHeight < expanded.blurHeight)
        // 纯色档在收起态同样保留整块背景，不会只剩一条分栏行悬在内容上。
        val solidCollapsed = resolveHomeTopPinnedChromeLayout(
            statusBarHeight = 44.dp,
            visibleSearchHeight = 0.dp,
            tabRowHeight = 30.dp,
            searchToTabsSpacing = preset.searchToTabsSpacing,
            renderMode = HomeTopChromeRenderMode.PLAIN,
            alwaysReserveBackground = true,
            panelVerticalInset = inset,
        )
        assertEquals(collapsed.blurHeight, solidCollapsed.blurHeight)
    }

    /** 材质档位是顶栏渲染模式的唯一来源：档位定了，磨砂与纯色不再互相覆盖。 */
    @Test
    fun `material tier drives the top chrome render mode`() {
        assertEquals(
            HomeTopChromeRenderMode.PLAIN,
            resolveHomeTopBarBackgroundRenderMode(
                materialMode = resolveHomeTopChromeMaterialMode(
                    isHeaderBlurEnabled = false,
                    isBottomBarBlurEnabled = false,
                    isLiquidGlassEnabled = false,
                ),
                isGlassSupported = true,
                hasBackdrop = true,
                hasHazeState = true,
            )
        )
        assertEquals(
            HomeTopChromeRenderMode.BLUR,
            resolveHomeTopBarBackgroundRenderMode(
                materialMode = resolveHomeTopChromeMaterialMode(
                    isHeaderBlurEnabled = true,
                    isBottomBarBlurEnabled = false,
                    isLiquidGlassEnabled = false,
                ),
                isGlassSupported = true,
                hasBackdrop = true,
                hasHazeState = true,
            )
        )
    }
}
