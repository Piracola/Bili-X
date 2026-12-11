package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.resolveAppTopChromePolicy
import com.android.bilix.app.feature.home.resolveEffectiveHomeTopChromeHeight
import com.android.bilix.app.feature.home.resolveHomeTopPanelInnerPadding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `tab dock only samples the backdrop in the liquid glass quality`() {
        assertTrue(shouldHomeTopTabDockSampleBackdrop(TopTabMaterialMode.LIQUID_GLASS))
        assertFalse(shouldHomeTopTabDockSampleBackdrop(TopTabMaterialMode.BLUR))
        assertFalse(shouldHomeTopTabDockSampleBackdrop(TopTabMaterialMode.PLAIN))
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

        // 面板留白加在搜索行上方与分栏行下方：衬底跟着长，分栏底板才不会探出衬底。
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

        // 列表预留的顶栏高度必须等于实际画出的衬底高度：否则分栏底板与内容之间会切出台阶。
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
}
