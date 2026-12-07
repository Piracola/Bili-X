package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import com.android.bilix.app.core.ui.components.AppPlatformNavigationBarDisplayMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BottomBarMiuixPolicyTest {

    @Test
    fun `plain Miuix floating bar is used only without glass and blur`() {
        assertTrue(shouldUsePlainMiuixFloatingBar(glassEnabled = false, blurEnabled = false))
        assertFalse(shouldUsePlainMiuixFloatingBar(glassEnabled = true, blurEnabled = false))
        assertFalse(shouldUsePlainMiuixFloatingBar(glassEnabled = false, blurEnabled = true))
    }

    @Test
    fun `runtime low blur budget disables expensive liquid glass effects`() {
        assertTrue(
            shouldRenderBottomBarLiquidGlassEffects(
                glassEnabled = true,
                forceLowBlurBudget = false,
            )
        )
        assertFalse(
            shouldRenderBottomBarLiquidGlassEffects(
                glassEnabled = true,
                forceLowBlurBudget = true,
            )
        )
        assertFalse(
            shouldRenderBottomBarLiquidGlassEffects(
                glassEnabled = false,
                forceLowBlurBudget = false,
            )
        )
    }

    @Test
    fun `floating android native bottom bar adopts miuix chrome defaults`() {
        val spec = resolveMd3BottomBarFloatingChromeSpec(isFloating = true)

        assertEquals(50f, spec.cornerRadiusDp)
        assertEquals(36f, spec.horizontalOutsidePaddingDp)
        assertEquals(12f, spec.innerHorizontalPaddingDp)
        assertEquals(12f, spec.itemSpacingDp)
        assertEquals(1f, spec.shadowElevationDp)
        assertFalse(spec.showDivider)
    }

    @Test
    fun `material label mode maps to matching miuix display mode`() {
        assertEquals(
            Md3BottomBarDisplayMode.IconAndText,
            resolveMd3BottomBarDisplayMode(labelMode = 0)
        )
        assertEquals(
            Md3BottomBarDisplayMode.IconOnly,
            resolveMd3BottomBarDisplayMode(labelMode = 1)
        )
        assertEquals(
            Md3BottomBarDisplayMode.TextOnly,
            resolveMd3BottomBarDisplayMode(labelMode = 2)
        )
        assertEquals(
            Md3BottomBarDisplayMode.IconAndText,
            resolveMd3BottomBarDisplayMode(labelMode = 99)
        )
    }

    @Test
    fun `platform navigation display mode maps text-only onto icon-with-selected-label`() {
        assertEquals(
            AppPlatformNavigationBarDisplayMode.ICON_AND_TEXT,
            Md3BottomBarDisplayMode.IconAndText.toAppPlatformNavigationDisplayMode()
        )
        assertEquals(
            AppPlatformNavigationBarDisplayMode.ICON_ONLY,
            Md3BottomBarDisplayMode.IconOnly.toAppPlatformNavigationDisplayMode()
        )
        assertEquals(
            AppPlatformNavigationBarDisplayMode.ICON_WITH_SELECTED_LABEL,
            Md3BottomBarDisplayMode.TextOnly.toAppPlatformNavigationDisplayMode()
        )
    }

    @Test
    fun `official miuix navigation item is used without skin chrome`() {
        assertTrue(
            shouldUseMiuixOfficialNavigationBarItem(
                skinIconPath = null,
                labelScrimAlpha = 0f
            )
        )
        assertFalse(
            shouldUseMiuixOfficialNavigationBarItem(
                skinIconPath = "/skin/home.png",
                labelScrimAlpha = 0f
            )
        )
        assertFalse(
            shouldUseMiuixOfficialNavigationBarItem(
                skinIconPath = null,
                labelScrimAlpha = 0.4f
            )
        )
    }

    @Test
    fun `docked miuix bottom item uses theme color when selected`() {
        val themeColor = Color(0xFFE85A91)
        val neutralColor = Color(0xFF9A9AA0)

        assertEquals(
            themeColor,
            resolveMiuixDockedBottomBarItemColor(
                selected = true,
                selectedColor = themeColor,
                unselectedColor = neutralColor
            )
        )
        assertEquals(
            neutralColor,
            resolveMiuixDockedBottomBarItemColor(
                selected = false,
                selectedColor = themeColor,
                unselectedColor = neutralColor
            )
        )
    }
}
