package com.android.bilix.app.core.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.android.bilix.app.core.store.ThemeModeRoleOverrides
import com.android.bilix.app.core.store.ThemeRoleOverrides
import com.android.bilix.app.feature.settings.Md3ColorSource
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.dynamicColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ThemeRoleOverridePolicyTest {

    @Test
    fun enablingAdvancedPalette_keepsCustomSeedAndDoesNotRegenerateFromResolvedAccents() {
        val base = themeRoleOverridesFromSchemes(lightColorScheme(), darkColorScheme())
        val result = enableThemeRoleOverrides(ThemeRoleOverrides(), base, "#007AFF")
        assertTrue(result.enabled)
        assertEquals("#007AFF", result.light.controlAccentHex)
        assertEquals("#007AFF", result.dark.controlAccentHex)
        assertEquals(base.light.backgroundHex, result.light.backgroundHex)
        val legacy = enableThemeRoleOverrides(base.copy(enabled = true), base, "#007AFF")
        assertEquals(result, legacy)
    }

    @Test
    fun reenablingAdvancedPalette_preservesEditedControlSeedsAndSurfaces() {
        val edited = ThemeRoleOverrides(
            light = ThemeModeRoleOverrides("#FFF000", "#111111", "#555555", "#34C759"),
            dark = ThemeModeRoleOverrides("#121212", "#EEEEEE", "#AAAAAA", "#FF9500"),
        )
        val base = themeRoleOverridesFromSchemes(lightColorScheme(), darkColorScheme())
        assertEquals(edited.copy(enabled = true), enableThemeRoleOverrides(edited, base, "#007AFF"))
    }

    @Test
    fun wallpaperSource_disablesAppRoleOverridesWithoutDeletingThem() {
        val overrides = ThemeRoleOverrides(enabled = true)

        val wallpaperResult = resolveEffectiveThemeRoleOverrides(
            Md3ColorSource.FOLLOW_WALLPAPER,
            overrides
        )
        val customResult = resolveEffectiveThemeRoleOverrides(Md3ColorSource.CUSTOM, overrides)

        assertFalse(wallpaperResult.enabled)
        assertEquals(overrides.light, wallpaperResult.light)
        assertEquals(overrides.dark, wallpaperResult.dark)
        assertEquals(overrides, customResult)
    }

    @Test
    fun customSource_keepsAdvancedRoleOverrides() {
        val overrides = ThemeRoleOverrides(
            enabled = true,
            light = ThemeModeRoleOverrides("#F4F0E8", "#201A17", "#655D57", "#FFF000"),
        )

        val result = resolveEffectiveThemeRoleOverrides(
            source = Md3ColorSource.CUSTOM,
            overrides = overrides,
        )

        assertTrue(result.enabled)
        assertEquals(overrides.light, result.light)
        assertEquals(overrides.dark, result.dark)
    }

    @Test
    fun miuixAdvancedStartingValues_useNativeCanvasAndTextIncludingAmoled() {
        val light = lightColorScheme(background = Color.Red, onBackground = Color.Green)
        val dark = darkColorScheme(background = Color.Blue, onBackground = Color.Yellow)
        for (amoled in listOf(false, true)) {
            val result = themeRoleOverridesFromSchemes(light, dark, amoled)
            val nativeLight = resolveNativeMiuixColors(light, false, amoled)
            val nativeDark = resolveNativeMiuixColors(dark, true, amoled)
            assertFalse(result.enabled)
            assertEquals(formatMd3CustomColorHex(nativeLight.surface), result.light.backgroundHex)
            assertEquals(formatMd3CustomColorHex(nativeLight.onSurface), result.light.primaryTextHex)
            assertEquals(formatMd3CustomColorHex(nativeLight.onSurfaceVariantSummary), result.light.secondaryTextHex)
            assertEquals(formatMd3CustomColorHex(nativeDark.surface), result.dark.backgroundHex)
            assertEquals(formatMd3CustomColorHex(nativeDark.onSurface), result.dark.primaryTextHex)
            assertEquals(formatMd3CustomColorHex(nativeDark.onSurfaceVariantSummary), result.dark.secondaryTextHex)
        }
    }

    @Test
    fun standardCustomColor_alignsExactSeedAcrossModes() {
        val seed = Color(0xFF007AFF)
        // 折叠后只剩一套界面风格：标准自定义色在明暗两种模式下都对齐所选种子。
        for (dark in listOf(false, true)) {
            val base = if (dark) darkColorScheme(primary = Color(0xFFA8C7FA)) else lightColorScheme(primary = Color(0xFF005AC1))
            val configured = resolveConfiguredMaterialScheme(
                base = base,
                overrides = ThemeRoleOverrides(),
                darkTheme = dark,
                paletteStyle = com.materialkolor.PaletteStyle.TonalSpot,
                colorSpec = com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.SPEC_2025,
                colorContrast = com.materialkolor.Contrast.Default,
                seedPaletteStyle = SeedPaletteStyle.Standard,
                source = Md3ColorSource.CUSTOM,
                customSeed = seed,
            )
            assertEquals(seed, configured.primary)
        }
    }

    @Test
    fun enabledOverrides_replaceSurfacesButGenerateControlRolePairs() {
        val overrides = ThemeRoleOverrides(
            enabled = true,
            light = ThemeModeRoleOverrides("#F4F0E8", "#201A17", "#655D57", "#FFF000"),
            dark = ThemeRoleOverrides().dark
        )

        val result = applyThemeRoleOverrides(lightColorScheme(), overrides, darkTheme = false)

        assertEquals(Color(0xFFF4F0E8), result.background)
        assertEquals(Color(0xFF201A17), result.onBackground)
        assertEquals(Color(0xFF655D57), result.onSurfaceVariant)
        assertEquals(Color.White, result.onPrimary)
        assertTrue(result.primary.luminance() < result.onPrimary.luminance())
        assertTrue(themeRoleContrastRatio(
            formatMd3CustomColorHex(result.onPrimary), formatMd3CustomColorHex(result.primary)
        ) >= 3f)
    }

    @Test
    fun blueControlSeed_usesDifferentLightAndDarkRolePairsInsteadOfBlackWhiteSelection() {
        val overrides = ThemeRoleOverrides(
            enabled = true,
            light = ThemeModeRoleOverrides("#FFFFFF", "#111111", "#555555", "#007AFF"),
            dark = ThemeModeRoleOverrides("#121212", "#EEEEEE", "#AAAAAA", "#007AFF"),
        )
        val light = applyThemeRoleOverrides(lightColorScheme(), overrides, darkTheme = false)
        val dark = applyThemeRoleOverrides(darkColorScheme(), overrides, darkTheme = true)

        // 2025 规范下 onPrimary 是带冷调的近白生成色，不是旧版的纯白。
        val generatedLight = dynamicColorScheme(
            seedColor = Color(0xFF007AFF),
            isDark = false,
            style = PaletteStyle.TonalSpot,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            contrastLevel = Contrast.Default.value,
        )
        assertEquals(generatedLight.onPrimary, light.onPrimary)
        assertNotEquals(Color.White, light.onPrimary)
        assertTrue(light.onPrimary.luminance() > 0.9f)
        assertTrue(light.primary.luminance() < light.onPrimary.luminance())
        assertTrue(dark.primary.luminance() > dark.onPrimary.luminance())
        assertTrue(dark.onPrimary != Color.Black)
        assertTrue(light.primary != dark.primary)
        // 2025 规范的 fixed 角色按明暗分别取值，不再是明暗共用的一组固定色。
        val generatedDark = dynamicColorScheme(
            seedColor = Color(0xFF007AFF),
            isDark = true,
            style = PaletteStyle.TonalSpot,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            contrastLevel = Contrast.Default.value,
        )
        assertEquals(generatedLight.primaryFixed, light.primaryFixed)
        assertEquals(generatedDark.primaryFixed, dark.primaryFixed)
        assertNotEquals(light.primaryFixed, dark.primaryFixed)
        assertNotEquals(light.onPrimary, dark.onPrimary)
        for (scheme in listOf(light, dark)) {
            assertTrue(themeRoleContrastRatio(
                formatMd3CustomColorHex(scheme.onPrimary), formatMd3CustomColorHex(scheme.primary)
            ) >= 3f)
        }
    }

    @Test
    fun contrastWarning_allowsGoodContrastAndFlagsWeakText() {
        assertFalse(
            hasThemeRoleContrastWarning(
                ThemeModeRoleOverrides("#FFFFFF", "#111111", "#555555", "#0061A4")
            )
        )
        assertTrue(
            hasThemeRoleContrastWarning(
                ThemeModeRoleOverrides("#FFFFFF", "#EEEEEE", "#F2F2F2", "#0061A4")
            )
        )
    }

    @Test
    fun currentSchemes_becomeAdvancedColorStartingValues() {
        val lightScheme = lightColorScheme(
            primary = Color(0xFF00BCD4),
            background = Color(0xFFF8FDFF),
            onBackground = Color(0xFF102023),
            onSurfaceVariant = Color(0xFF405C61)
        )
        val darkScheme = darkColorScheme(
            primary = Color(0xFF4FD8EA),
            background = Color(0xFF071416),
            onBackground = Color(0xFFD8F6FA),
            onSurfaceVariant = Color(0xFFA8C9CE)
        )

        val result = themeRoleOverridesFromSchemes(lightScheme = lightScheme, darkScheme = darkScheme)

        // 高级编辑器的起始值取当前材质实际画布（Miuix 原生 surface 与文本角色），
        // 不是入参里的 background / onBackground / onSurfaceVariant 字段。
        val nativeLight = resolveNativeMiuixColors(lightScheme, false, false)
        val nativeDark = resolveNativeMiuixColors(darkScheme, true, false)
        assertFalse(result.enabled)
        // 独立锚点：Miuix 原生画布的字面值，不依赖生产函数自证。
        assertEquals("#F7F7F7", result.light.backgroundHex)
        assertEquals("#121212", result.dark.backgroundHex)
        assertEquals(formatMd3CustomColorHex(nativeLight.surface), result.light.backgroundHex)
        assertEquals(formatMd3CustomColorHex(nativeLight.onSurface), result.light.primaryTextHex)
        assertEquals(
            formatMd3CustomColorHex(nativeLight.onSurfaceVariantSummary),
            result.light.secondaryTextHex,
        )
        assertEquals(formatMd3CustomColorHex(lightScheme.primary), result.light.controlAccentHex)
        assertEquals(formatMd3CustomColorHex(nativeDark.surface), result.dark.backgroundHex)
        assertEquals(formatMd3CustomColorHex(nativeDark.onSurface), result.dark.primaryTextHex)
        assertEquals(
            formatMd3CustomColorHex(nativeDark.onSurfaceVariantSummary),
            result.dark.secondaryTextHex,
        )
        assertEquals(formatMd3CustomColorHex(darkScheme.primary), result.dark.controlAccentHex)
    }

    @Test
    fun customThemeColor_updatesEnabledAdvancedControlColors() {
        val overrides = ThemeRoleOverrides(
            enabled = true,
            light = ThemeModeRoleOverrides("#FFFFFF", "#111111", "#555555", "#0061A4"),
            dark = ThemeModeRoleOverrides("#000000", "#EEEEEE", "#AAAAAA", "#4FD8EA")
        )

        val result = syncThemeRoleControlAccent(overrides, "#FA7298")

        assertEquals("#FA7298", result.light.controlAccentHex)
        assertEquals("#FA7298", result.dark.controlAccentHex)
        assertEquals("#FFFFFF", result.light.backgroundHex)
        assertEquals("#000000", result.dark.backgroundHex)
        assertEquals(
            ThemeRoleOverrides(),
            syncThemeRoleControlAccent(ThemeRoleOverrides(), "#FA7298")
        )
    }
}
