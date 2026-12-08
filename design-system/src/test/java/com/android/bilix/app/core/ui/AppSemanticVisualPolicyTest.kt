package com.android.bilix.app.core.ui

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppSemanticVisualPolicyTest {

    private val palette = AppSemanticAccentPalette(
        primary = Color(0xFF112233),
        secondary = Color(0xFF223344),
        tertiary = Color(0xFF334455),
        error = Color(0xFF445566),
    )

    // 折叠后语义策略只剩一份：图标家族固定 Miuix，并偏好分组列表卡片。
    @Test
    fun semanticVisualPolicyUsesNativeMiuixIconFamily() {
        val policy = resolveAppSemanticVisualPolicy(
            materialPalette = palette,
        )

        assertEquals(AppSemanticIconFamily.MIUIX, policy.iconFamily)
        assertTrue(policy.prefersGroupedListCards)
        assertEquals(palette, policy.accentPalette)
    }

    @Test
    fun chromeLiquidGlassOnlyHonorsGlobalEntry() {
        assertFalse(
            resolveAppChromeLiquidGlassEnabled(
                androidNativeEnabled = false,
            )
        )
        assertEquals(
            true,
            resolveAppChromeLiquidGlassEnabled(
                androidNativeEnabled = true,
            )
        )
    }

    @Test
    fun staticMaterialPaletteCollapsesNonErrorAccentsToPrimary() {
        val scheme = lightColorScheme(
            primary = Color(0xFFAA3366),
            secondary = Color(0xFF335577),
            tertiary = Color(0xFF556677),
            error = Color(0xFFCC1122),
        )
        val staticPalette = resolveAppSemanticAccentPalette(
            colorScheme = scheme,
            useSemanticAccentRoles = false,
        )

        assertEquals(scheme.primary, staticPalette.primary)
        assertEquals(scheme.primary, staticPalette.secondary)
        assertEquals(scheme.primary, staticPalette.tertiary)
        assertEquals(scheme.error, staticPalette.error)
    }
}
