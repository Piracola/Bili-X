package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class AppIconStylePolicyTest {

    // 折叠后图标样式不再按 uiStyle 派生：AUTO 保持 AUTO。
    @Test
    fun `auto style stays auto`() {
        assertEquals(
            AppIconStyle.AUTO,
            resolveAppIconStyle(AppIconStyle.AUTO),
        )
    }

    @Test
    fun `explicit style is preserved`() {
        assertEquals(
            AppIconStyle.MD3_STANDARD,
            resolveAppIconStyle(AppIconStyle.MD3_STANDARD),
        )
        assertEquals(
            AppIconStyle.THEME_CONTAINER,
            resolveAppIconStyle(AppIconStyle.THEME_CONTAINER),
        )
    }

    @Test
    fun `preference parsing falls back to auto`() {
        assertEquals(AppIconStyle.THEME_CONTAINER, resolveAppIconStylePreference("THEME_CONTAINER"))
        assertEquals(AppIconStyle.MD3_STANDARD, resolveAppIconStylePreference("MD3_STANDARD"))
        assertEquals(AppIconStyle.SOFT_COLORFUL, resolveAppIconStylePreference("SOFT_COLORFUL"))
        assertEquals(AppIconStyle.VIVID_COLORFUL, resolveAppIconStylePreference("VIVID_COLORFUL"))
        assertEquals(AppIconStyle.AUTO, resolveAppIconStylePreference(null))
        assertEquals(AppIconStyle.AUTO, resolveAppIconStylePreference("UNKNOWN_VALUE"))
    }

    @Test
    fun `md3 standard style forces material glyph family`() {
        val palette = AppSemanticAccentPalette(
            primary = androidx.compose.ui.graphics.Color(0xFF112233),
            secondary = androidx.compose.ui.graphics.Color(0xFF223344),
            tertiary = androidx.compose.ui.graphics.Color(0xFF334455),
            error = androidx.compose.ui.graphics.Color(0xFF445566),
        )
        val md3Policy = resolveAppSemanticVisualPolicy(
            materialPalette = palette,
            iconStyle = AppIconStyle.MD3_STANDARD,
        )
        assertEquals(AppSemanticIconFamily.MATERIAL, md3Policy.effectiveIconFamily)
        assertEquals(AppSemanticIconFamily.MIUIX, md3Policy.iconFamily)

        val themeContainerPolicy = resolveAppSemanticVisualPolicy(
            materialPalette = palette,
            iconStyle = AppIconStyle.THEME_CONTAINER,
        )
        assertEquals(AppSemanticIconFamily.MIUIX, themeContainerPolicy.effectiveIconFamily)
    }

    @Test
    fun `top chrome policy resolves from icon style`() {
        val md3Chrome = resolveAppTopChromePolicy(
            iconStyle = AppIconStyle.MD3_STANDARD,
        )
        assertEquals(AppSemanticIconFamily.MATERIAL, md3Chrome.effectiveIconFamily)
        assertEquals(AppIconStyle.MD3_STANDARD, md3Chrome.iconStyle)
        assertEquals(AppTopTabPresentation.MATERIAL_UNDERLINE, md3Chrome.tabPresentation)

        val defaultChrome = resolveAppTopChromePolicy()
        assertEquals(AppTopTabPresentation.MATERIAL_UNDERLINE, defaultChrome.tabPresentation)
        assertEquals(AppIconStyle.AUTO, defaultChrome.iconStyle)
    }
}
