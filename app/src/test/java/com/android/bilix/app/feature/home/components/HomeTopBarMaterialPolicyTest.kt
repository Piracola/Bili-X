package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
}
