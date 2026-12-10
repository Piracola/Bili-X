package com.android.bilix.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.android.bilix.app.feature.settings.Md3ColorSource
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class SeedColorSchemeTest {
    private val seed = Color(0xFF6750A4)

    // ColorScheme 不是数据类，assertEquals 走引用比较；逐角色取值后才能比内容。
    private fun ColorScheme.roleValues(): List<Color> = listOf(
        primary, onPrimary, primaryContainer, onPrimaryContainer,
        secondary, onSecondary, secondaryContainer, onSecondaryContainer,
        tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
        error, onError, errorContainer, onErrorContainer,
        background, onBackground, surface, onSurface,
        surfaceVariant, onSurfaceVariant, surfaceTint, inversePrimary,
        inverseSurface, inverseOnSurface, outline, outlineVariant,
        scrim, surfaceBright, surfaceDim,
        surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
        surfaceContainerHigh, surfaceContainerHighest,
        primaryFixed, primaryFixedDim, onPrimaryFixed, onPrimaryFixedVariant,
        secondaryFixed, secondaryFixedDim, onSecondaryFixed, onSecondaryFixedVariant,
        tertiaryFixed, tertiaryFixedDim, onTertiaryFixed, onTertiaryFixedVariant,
    )

    // alignMaterialSurfacesWithMiuix(preserveMaterialAccentRoles = true) 只保留生成的主色/强调色与固定色，
    // surface 家族按 Miuix 原生画布重写，因此这里只比这些角色。
    private fun ColorScheme.accentRoles(): List<Color> = listOf(
        primary, onPrimary, primaryContainer, onPrimaryContainer,
        secondary, onSecondary, secondaryContainer, onSecondaryContainer,
        tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
        error, onError, errorContainer, onErrorContainer,
        primaryFixed, primaryFixedDim, onPrimaryFixed, onPrimaryFixedVariant,
        secondaryFixed, secondaryFixedDim, onSecondaryFixed, onSecondaryFixedVariant,
        tertiaryFixed, tertiaryFixedDim, onTertiaryFixed, onTertiaryFixedVariant,
    )

    @Test
    fun storedStylesPreserveExistingSettingsAndUnknownValuesFallBack() {
        assertEquals(21, SeedPaletteStyle.entries.count { it.enabled })
        assertEquals(SeedPaletteStyle.Standard, SeedPaletteStyle.fromStored(null))
        assertEquals(SeedPaletteStyle.Standard, SeedPaletteStyle.fromStored("future_style"))
        SeedPaletteStyle.entries.forEach { assertEquals(it, SeedPaletteStyle.fromStored(it.name)) }
    }

    @Test
    fun dynamicPresetPrimaryRolesMatchUpstream501Fixtures() {
        // flex_seed_scheme 5.0.1/test/flex_seed_scheme_test.dart FCS7.017–023.
        // The fixtures provide additional seeds; only primary roles are asserted
        // because their primary seed is 0xFF6750A4 and independent of those inputs.
        val expected = listOf(
            Triple(SeedPaletteStyle.Fidelity, 0xFF4F378A, 0xFF6750A4),
            Triple(SeedPaletteStyle.Monochrome, 0xFF000000, 0xFF3B3B3B),
            Triple(SeedPaletteStyle.Neutral, 0xFF615C6B, 0xFFE7DFF2),
            Triple(SeedPaletteStyle.Vibrant, 0xFF6F19FF, 0xFFE9DDFF),
            Triple(SeedPaletteStyle.Expressive, 0xFF006B5A, 0xFF95F4DC),
            Triple(SeedPaletteStyle.Content, 0xFF4F378A, 0xFF6750A4),
            Triple(SeedPaletteStyle.Rainbow, 0xFF6750A4, 0xFFE9DDFF),
            Triple(SeedPaletteStyle.FruitSalad, 0xFF00639C, 0xFFCEE5FF),
        )
        expected.forEach { (style, primary, container) ->
            val scheme = createRawSeedColorScheme(seed, false, style)
            assertEquals(Color(primary), scheme.primary, "${style.name}.primary")
            assertEquals(Color(container), scheme.primaryContainer, "${style.name}.primaryContainer")
        }
    }

    @Test
    fun generatedRolesSurviveBothGlassBranchesAndMatchPresetPreview() {
        for (style in SeedPaletteStyle.entries.filter { it.enabled }) {
            for (dark in listOf(false, true)) {
                val generated = createSeedColorScheme(seed, dark, style)
                val swatch = resolveThemePresetPaletteSwatch(seed, dark, colorSpec = ColorSpec.SpecVersion.SPEC_2021, seedPaletteStyle = style)
                fun endpoint(glass: Boolean) = resolveAppThemeEndpointPalette(
                    base = generated,
                    source = Md3ColorSource.CUSTOM,
                    darkTheme = dark,
                    customSeed = Color.Red,
                    liquidGlassEnabled = glass,
                    preserveGeneratedPalette = true,
                ).material
                val plain = endpoint(glass = false)
                val glass = endpoint(glass = true)
                assertEquals(plain.roleValues(), glass.roleValues(), "${style.name}, dark=$dark")
                for (result in listOf(plain, glass)) {
                    assertEquals(generated.accentRoles(), result.accentRoles(), "${style.name}, dark=$dark")
                    assertEquals(result.primary, swatch.primary)
                    assertEquals(result.tertiary, swatch.tertiary)
                    assertEquals(result.primaryContainer, swatch.primaryContainer)
                }
            }
        }
    }

    @Test
    fun nativeMiuixKeepsGeneratedAccentRolesWhenGlassIsToggled() {
        val base = createSeedColorScheme(seed, false, SeedPaletteStyle.Jolly)
        fun endpoint(glass: Boolean) = resolveAppThemeEndpointPalette(
            base = base,
            source = Md3ColorSource.CUSTOM,
            darkTheme = false,
            customSeed = Color.Red,
            liquidGlassEnabled = glass,
            preserveGeneratedPalette = true,
        )
        for (glass in listOf(false, true)) {
            assertEquals(base.primary, endpoint(glass).miuix.primary)
            assertEquals(base.onPrimary, endpoint(glass).miuix.onPrimary)
            assertEquals(base.primaryContainer, endpoint(glass).miuix.primaryContainer)
            assertEquals(base.onPrimaryContainer, endpoint(glass).miuix.onPrimaryContainer)
            assertEquals(base.primary, endpoint(glass).material.primary)
        }
        assertEquals(base.surface, endpoint(false).miuix.surface)
        assertEquals(base.surfaceContainer, endpoint(false).miuix.surfaceContainer)
    }

    @Test
    fun legacyOnlyStylesKeepTheirOwnRulesRegardlessOfStandardColorSpec() {
        val actual = createBiliPaiStyleColorScheme(
            seed, false, false, PaletteStyle.Monochrome, ColorSpec.SpecVersion.SPEC_2025,
            seedPaletteStyle = SeedPaletteStyle.CandyPop,
        )
        assertEquals(createSeedColorScheme(seed, false, SeedPaletteStyle.CandyPop).roleValues(), actual.roleValues())
        assertNotEquals(actual.primary, seed)
    }

    @Test
    fun pureBlackAdjustmentsRetainUnchangedTertiaryAndFixedRoles() {
        val base = createSeedColorScheme(seed, true, SeedPaletteStyle.CandyPop)
        val dark = createSeedColorScheme(seed, true, SeedPaletteStyle.CandyPop, pureBlack = true)
        assertEquals(Color.Black, dark.surface)
        assertEquals(Color.Black, dark.background)
        assertNotEquals(base.primary, dark.primary)
        assertEquals(base.tertiary, dark.tertiary)
        assertEquals(base.primaryFixed, dark.primaryFixed)
        assertEquals(base.surfaceContainerLow, dark.surfaceContainerLow)
    }

    @Test
    fun fixedStyleTablesKeepTheirDistinctChromaAndToneRules() {
        assertFalse(SeedPaletteStyle.Material3Legacy.isDynamic)
        assertEquals(99, SeedTones.forStyle(SeedPaletteStyle.Material3Legacy, false).surfaceTone)
        assertEquals(10, SeedTones.forStyle(SeedPaletteStyle.Material3Legacy, true).surfaceTone)
        assertEquals(0.0, SeedTones.forStyle(SeedPaletteStyle.OneHue, true).tertiaryHueRotation)
        assertEquals(70.0, SeedTones.forStyle(SeedPaletteStyle.UltraContrast, false).secondaryMinChroma)
        assertEquals(60, SeedTones.forStyle(SeedPaletteStyle.CandyPop, false).secondaryTone)
        assertEquals(50, SeedTones.forStyle(SeedPaletteStyle.Chroma, false).secondaryTone)
    }
}
