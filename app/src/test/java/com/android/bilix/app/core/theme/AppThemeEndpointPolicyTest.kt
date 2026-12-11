package com.android.bilix.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.android.bilix.app.core.store.AppThemeSettings
import com.android.bilix.app.core.store.WallpaperPaletteOverrides
import com.android.bilix.app.core.store.WallpaperPaletteRole
import com.android.bilix.app.feature.settings.Md3ColorSource
import com.android.bilix.app.feature.video.player.resolvePlaybackNotificationAccentColor
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import top.yukonga.miuix.kmp.theme.Colors

class AppThemeEndpointPolicyTest {
    @Test
    fun standardMiuixCustomColorsUseNativeNeutralSurfacesAndExactAccentAcrossMaterials() {
        for (dark in listOf(false, true)) {
            for (amoled in if (dark) listOf(false, true) else listOf(false)) {
                for (seed in listOf(Color(0xFFF36595), Color(0xFF34C759), Color.White, Color.Black, Color(0xFF007AFF))) {
                    val base = createBiliPaiStyleColorScheme(
                        seed, dark, amoled, PaletteStyle.TonalSpot, ColorSpec.SpecVersion.SPEC_2025,
                    )
                    val endpoint = resolveAppThemeEndpointPalette(
                        base, Md3ColorSource.CUSTOM, dark,
                        amoledDarkTheme = amoled, customSeed = seed, liquidGlassEnabled = false,
                    )
                    val glass = resolveAppThemeEndpointPalette(
                        base, Md3ColorSource.CUSTOM, dark,
                        amoledDarkTheme = amoled, customSeed = seed, liquidGlassEnabled = true,
                    )
                    val expectedNative = resolveNativeMiuixColors(base, dark, amoled)
                    val colors = endpoint.miuix
                    assertEquals(seed, colors.primary)
                    assertEquals(resolveReadableForeground(seed), colors.onPrimary)
                    assertEquals(colors.primaryContainer, colors.secondaryContainer)
                    assertEquals(colors.onPrimaryContainer, colors.onSecondaryContainer)
                    assertEquals(expectedNative.surface, colors.surface)
                    assertEquals(expectedNative.background, colors.background)
                    assertEquals(expectedNative.surfaceContainer, colors.surfaceContainer)
                    assertEquals(expectedNative.secondary, colors.secondary)
                    assertEquals(expectedNative.onSecondary, colors.onSecondary)
                    assertEquals(seed, colors.sliderKeyPointForeground)
                    assertEquals(seed, endpoint.material.primary)
                    assertEquals(colors.onPrimary, endpoint.material.onPrimary)
                    assertEquals(colors.surface, endpoint.material.background)
                    assertEquals(colors.surface, endpoint.material.surface)
                    assertEquals(colors.surfaceContainer, endpoint.material.surfaceContainer)
                    assertEquals(colors.secondaryContainer, endpoint.material.secondaryContainer)
                    assertEquals(colors.onSecondaryContainer, endpoint.material.onSecondaryContainer)
                    assertEquals(seed, endpoint.liquidAccent)
                    assertEquals(endpoint.liquidAccent, glass.liquidAccent)
                    assertEquals(colors.primary, glass.miuix.primary)
                    assertEquals(colors.primaryContainer, glass.miuix.primaryContainer)
                    assertEquals(colors.onPrimaryContainer, glass.miuix.onPrimaryContainer)
                    assertEquals(colors.surface, glass.miuix.surface)
                    assertEquals(colors.secondaryContainer, glass.material.secondaryContainer)
                    assertEquals(colors.onSecondaryContainer, glass.material.onSecondaryContainer)
                }
            }
        }
    }

    @Test
    fun materialCustomSelectionUsesExactAccentInBothGlassStatesOnNativeMiuixCanvas() {
        for (dark in listOf(false, true)) {
            val seed = Color(0xFF007AFF)
            val base = createBiliPaiStyleColorScheme(
                seed, dark, false, PaletteStyle.Expressive, ColorSpec.SpecVersion.SPEC_2025,
            )
            // 生产（AppThemeEndpointPolicy.kt:32-36）把自定义色的 lerp 基底换成 Miuix 原生画布，
            // 不再用 base.surface；期望值必须按同一张原生画布推。
            val native = resolveNativeMiuixColors(base, dark, false)
            val expected = alignCustomAccentColorScheme(base.copy(surface = native.surface), seed)
            val endpoint = resolveAppThemeEndpointPalette(
                base, Md3ColorSource.CUSTOM, dark,
                customSeed = seed, liquidGlassEnabled = false,
            )
            val glassConfigured = alignLiquidAccentColorScheme(
                scheme = base,
                accent = seed,
                liquidGlassEnabled = true,
                source = Md3ColorSource.CUSTOM,
            )
            val glass = resolveAppThemeEndpointPalette(
                glassConfigured, Md3ColorSource.CUSTOM, dark,
                customSeed = seed, liquidGlassEnabled = true,
            )
            assertEquals(seed, endpoint.material.primary)
            assertEquals(seed, endpoint.liquidAccent)
            assertEquals(expected.onPrimary, endpoint.material.onPrimary)
            assertEquals(expected.primaryContainer, endpoint.material.primaryContainer)
            assertEquals(expected.secondaryContainer, endpoint.material.secondaryContainer)
            assertEquals(expected.onSecondaryContainer, endpoint.material.onSecondaryContainer)
            assertEquals(native.surface, endpoint.material.surface)
            assertEquals(native.surfaceContainer, endpoint.material.surfaceContainer)
            // 字面量锚点（独立于生产函数推导）：
            // 亮色容器色 (209,226,251)、深色容器色 (23,36,54)，
            // 取自台账登记的生产实际值（亮色 0.81960785 / 0.8862745 / 0.9843137）。
            // 两档都钉，改 lerp 比例或换画布基底时任意一档都会红。
            assertEquals(
                listOf(
                    (endpoint.material.primaryContainer.red * 255f).roundToInt(),
                    (endpoint.material.primaryContainer.green * 255f).roundToInt(),
                    (endpoint.material.primaryContainer.blue * 255f).roundToInt(),
                ),
                if (dark) listOf(23, 36, 54) else listOf(209, 226, 251),
                "primaryContainer anchor",
            )
            assertTrue(
                calculateContrastRatio(
                    endpoint.material.onSecondaryContainer,
                    endpoint.material.secondaryContainer,
                ) >= ACCESSIBLE_TEXT_MIN_CONTRAST
            )
            // 玻璃开关消费同一份调色板：Material3 的 ColorScheme（依赖版本
            // material3-android 1.5.0-alpha29）与 Miuix 的 Colors（miuix-ui-android 0.9.5-rc04）
            // 都没覆写 equals/hashCode（整体相等恒不成立），所以按「全部颜色角色」
            // 逐项比：48 个 material 角色 + 53 个 miuix 角色一个不漏；
            // 将来玻璃分支真的分叉时，任意角色不同都会红。
            assertEquals(materialRoles(endpoint.material), materialRoles(glass.material))
            assertEquals(miuixRoles(endpoint.miuix), miuixRoles(glass.miuix))
            assertEquals(endpoint.liquidAccent, glass.liquidAccent)
        }
    }

    @Test
    fun editedWallpaperRolesAgreeAcrossMaterialMiuixGlassAndNotifications() {
        val seed = Color(0xFF8054A8)
        val edits = mapOf(
            WallpaperPaletteRole.PRIMARY to "#007AFF",
            WallpaperPaletteRole.SECONDARY to "#34C759",
            WallpaperPaletteRole.TERTIARY to "#AF52DE",
            WallpaperPaletteRole.CONTAINER to "#123456",
        )
        val overrides = WallpaperPaletteOverrides(edits, edits)
        for (dark in listOf(false, true)) {
            val base = createBiliPaiStyleColorScheme(
                seed, dark, false, PaletteStyle.Expressive, ColorSpec.SpecVersion.SPEC_2025,
            )
            // 折叠后只剩一套界面风格：壁纸角色编辑只有明暗一条分叉。
            val endpoint = resolveAppThemeEndpointPalette(
                base, Md3ColorSource.WALLPAPER_RETONED, dark, wallpaperOverrides = overrides,
            )
            assertEquals(Color(0xFF007AFF), endpoint.material.primary)
            assertEquals(endpoint.material.primary, endpoint.miuix.primary)
            assertEquals(endpoint.material.primary, endpoint.liquidAccent)
            assertEquals(Color(0xFF34C759), endpoint.material.secondary)
            assertEquals(endpoint.material.secondary, endpoint.miuix.secondary)
            assertEquals(Color(0xFFAF52DE), endpoint.material.tertiary)
            assertEquals(Color(0xFF123456), endpoint.material.primaryContainer)
            assertEquals(endpoint.material.primaryContainer, endpoint.miuix.primaryContainer)
            assertEquals(endpoint.material.onPrimary, endpoint.miuix.onPrimary)
            val settings = AppThemeSettings(
                md3ColorSource = Md3ColorSource.WALLPAPER_RETONED,
                colorStyle = PaletteStyle.Expressive,
                wallpaperPaletteOverrides = overrides,
            )
            assertEquals(endpoint.material.primary, resolvePlaybackNotificationAccentColor(
                settings, dark, wallpaperSeed = seed,
            ))
        }
    }

    @Test
    fun restoringWallpaperRolesRestoresTheSameEndpointAsFreshSettings() {
        val base = createBiliPaiStyleColorScheme(
            Color(0xFF8054A8), false, false, PaletteStyle.TonalSpot, ColorSpec.SpecVersion.SPEC_2025,
        )
        val fresh = resolveAppThemeEndpointPalette(base, Md3ColorSource.WALLPAPER_RETONED, false)
        val reset = resolveAppThemeEndpointPalette(
            base, Md3ColorSource.WALLPAPER_RETONED, false,
            wallpaperOverrides = WallpaperPaletteOverrides(),
        )
        assertEquals(fresh.material.primary, reset.material.primary)
        assertEquals(fresh.material.secondary, reset.material.secondary)
        assertEquals(fresh.material.tertiary, reset.material.tertiary)
        assertEquals(fresh.material.primaryContainer, reset.material.primaryContainer)
        assertEquals(fresh.liquidAccent, reset.liquidAccent)
    }

    private fun materialRoles(scheme: ColorScheme): Map<String, Color> = mapOf(
        "primary" to scheme.primary,
        "onPrimary" to scheme.onPrimary,
        "primaryContainer" to scheme.primaryContainer,
        "onPrimaryContainer" to scheme.onPrimaryContainer,
        "inversePrimary" to scheme.inversePrimary,
        "secondary" to scheme.secondary,
        "onSecondary" to scheme.onSecondary,
        "secondaryContainer" to scheme.secondaryContainer,
        "onSecondaryContainer" to scheme.onSecondaryContainer,
        "tertiary" to scheme.tertiary,
        "onTertiary" to scheme.onTertiary,
        "tertiaryContainer" to scheme.tertiaryContainer,
        "onTertiaryContainer" to scheme.onTertiaryContainer,
        "background" to scheme.background,
        "onBackground" to scheme.onBackground,
        "surface" to scheme.surface,
        "onSurface" to scheme.onSurface,
        "surfaceVariant" to scheme.surfaceVariant,
        "onSurfaceVariant" to scheme.onSurfaceVariant,
        "surfaceTint" to scheme.surfaceTint,
        "inverseSurface" to scheme.inverseSurface,
        "inverseOnSurface" to scheme.inverseOnSurface,
        "error" to scheme.error,
        "onError" to scheme.onError,
        "errorContainer" to scheme.errorContainer,
        "onErrorContainer" to scheme.onErrorContainer,
        "outline" to scheme.outline,
        "outlineVariant" to scheme.outlineVariant,
        "scrim" to scheme.scrim,
        "surfaceBright" to scheme.surfaceBright,
        "surfaceDim" to scheme.surfaceDim,
        "surfaceContainer" to scheme.surfaceContainer,
        "surfaceContainerHigh" to scheme.surfaceContainerHigh,
        "surfaceContainerHighest" to scheme.surfaceContainerHighest,
        "surfaceContainerLow" to scheme.surfaceContainerLow,
        "surfaceContainerLowest" to scheme.surfaceContainerLowest,
        "primaryFixed" to scheme.primaryFixed,
        "primaryFixedDim" to scheme.primaryFixedDim,
        "onPrimaryFixed" to scheme.onPrimaryFixed,
        "onPrimaryFixedVariant" to scheme.onPrimaryFixedVariant,
        "secondaryFixed" to scheme.secondaryFixed,
        "secondaryFixedDim" to scheme.secondaryFixedDim,
        "onSecondaryFixed" to scheme.onSecondaryFixed,
        "onSecondaryFixedVariant" to scheme.onSecondaryFixedVariant,
        "tertiaryFixed" to scheme.tertiaryFixed,
        "tertiaryFixedDim" to scheme.tertiaryFixedDim,
        "onTertiaryFixed" to scheme.onTertiaryFixed,
        "onTertiaryFixedVariant" to scheme.onTertiaryFixedVariant
    )

    private fun miuixRoles(colors: Colors): Map<String, Color> = mapOf(
        "primary" to colors.primary,
        "onPrimary" to colors.onPrimary,
        "primaryVariant" to colors.primaryVariant,
        "onPrimaryVariant" to colors.onPrimaryVariant,
        "error" to colors.error,
        "onError" to colors.onError,
        "errorContainer" to colors.errorContainer,
        "onErrorContainer" to colors.onErrorContainer,
        "disabledPrimary" to colors.disabledPrimary,
        "disabledOnPrimary" to colors.disabledOnPrimary,
        "disabledPrimaryButton" to colors.disabledPrimaryButton,
        "disabledOnPrimaryButton" to colors.disabledOnPrimaryButton,
        "disabledPrimarySlider" to colors.disabledPrimarySlider,
        "primaryContainer" to colors.primaryContainer,
        "onPrimaryContainer" to colors.onPrimaryContainer,
        "secondary" to colors.secondary,
        "onSecondary" to colors.onSecondary,
        "secondaryVariant" to colors.secondaryVariant,
        "onSecondaryVariant" to colors.onSecondaryVariant,
        "disabledSecondary" to colors.disabledSecondary,
        "disabledOnSecondary" to colors.disabledOnSecondary,
        "disabledSecondaryVariant" to colors.disabledSecondaryVariant,
        "disabledOnSecondaryVariant" to colors.disabledOnSecondaryVariant,
        "secondaryContainer" to colors.secondaryContainer,
        "onSecondaryContainer" to colors.onSecondaryContainer,
        "secondaryContainerVariant" to colors.secondaryContainerVariant,
        "onSecondaryContainerVariant" to colors.onSecondaryContainerVariant,
        "tertiaryContainer" to colors.tertiaryContainer,
        "onTertiaryContainer" to colors.onTertiaryContainer,
        "tertiaryContainerVariant" to colors.tertiaryContainerVariant,
        "background" to colors.background,
        "onBackground" to colors.onBackground,
        "onBackgroundVariant" to colors.onBackgroundVariant,
        "surface" to colors.surface,
        "onSurface" to colors.onSurface,
        "surfaceVariant" to colors.surfaceVariant,
        "onSurfaceSecondary" to colors.onSurfaceSecondary,
        "onSurfaceVariantSummary" to colors.onSurfaceVariantSummary,
        "onSurfaceVariantActions" to colors.onSurfaceVariantActions,
        "disabledOnSurface" to colors.disabledOnSurface,
        "surfaceContainer" to colors.surfaceContainer,
        "onSurfaceContainer" to colors.onSurfaceContainer,
        "onSurfaceContainerVariant" to colors.onSurfaceContainerVariant,
        "surfaceContainerHigh" to colors.surfaceContainerHigh,
        "onSurfaceContainerHigh" to colors.onSurfaceContainerHigh,
        "surfaceContainerHighest" to colors.surfaceContainerHighest,
        "onSurfaceContainerHighest" to colors.onSurfaceContainerHighest,
        "outline" to colors.outline,
        "dividerLine" to colors.dividerLine,
        "windowDimming" to colors.windowDimming,
        "sliderKeyPoint" to colors.sliderKeyPoint,
        "sliderKeyPointForeground" to colors.sliderKeyPointForeground,
        "sliderBackground" to colors.sliderBackground
    )
}
