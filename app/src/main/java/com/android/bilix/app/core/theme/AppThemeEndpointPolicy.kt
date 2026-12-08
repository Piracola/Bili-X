package com.android.bilix.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.android.bilix.app.core.store.ThemeRoleOverrides
import com.android.bilix.app.core.store.WallpaperPaletteOverrides
import com.android.bilix.app.core.store.WallpaperPaletteRole
import com.android.bilix.app.feature.settings.Md3ColorSource

/** One endpoint resolver for app content, glass and notifications.
 * Call before animation and cache by settings/base palette, never by interpolated frame colors.
 * Each wallpaper role is overridden once. Native neutral surfaces retain their style. */
internal fun resolveAppThemeEndpointPalette(
    base: ColorScheme,
    source: Md3ColorSource,
    darkTheme: Boolean,
    amoledDarkTheme: Boolean = false,
    wallpaperOverrides: WallpaperPaletteOverrides = WallpaperPaletteOverrides(),
    customSeed: Color = base.primary,
    roleOverrides: ThemeRoleOverrides = ThemeRoleOverrides(),
    liquidGlassEnabled: Boolean = false,
    preserveGeneratedPalette: Boolean = false,
): AppThemePalette {
    val overridden = applyWallpaperPaletteOverrides(base, wallpaperOverrides, source, darkTheme)
    // Wallpaper edits can change a role's backdrop. Repair only extended foregrounds
    // before either native bridge; glass on/off consumes the same corrected palette.
    val configured = if (preserveGeneratedPalette) enforceSeedTextContrast(overridden) else overridden
    // Miuix 的原生控件和玻璃控件共用当前明暗模式解析后的主色。
    if (source == Md3ColorSource.CUSTOM && !roleOverrides.enabled && !preserveGeneratedPalette) {
        // 普通自定义色在 Miuix 下保留原生中性画布与卡片层次（亮色 #F7F7F7 / 纯白，
        // 深色 #121212 / AMOLED 纯黑），并将所选主色直接用于高亮与液态玻璃控件。
        val nativeBase = resolveNativeMiuixColors(
            configured, darkTheme, amoledDarkTheme, customRolesEnabled = false,
        )
        val accentAligned = alignCustomAccentColorScheme(
            configured.copy(surface = nativeBase.surface),
            customSeed,
        )
        val nativeMiuix = resolveNativeMiuixColors(
            accentAligned, darkTheme, amoledDarkTheme, customRolesEnabled = false,
        )
        val miuix = nativeMiuix.copy(
            secondaryContainer = nativeMiuix.primaryContainer,
            onSecondaryContainer = nativeMiuix.onPrimaryContainer,
        )
        val material = alignMaterialSurfacesWithMiuix(
            accentAligned, miuix, preserveMaterialAccentRoles = true,
        )
        return AppThemePalette(material, miuix, material.primary)
    }
    val generatedMiuix = resolveMiuixColorsFromMaterialBridge(
        createMiuixMaterialBridge(configured), darkTheme, useMonetMapping = true,
    )
    val miuix = if (source == Md3ColorSource.WALLPAPER_RETONED &&
        WallpaperPaletteRole.SECONDARY in wallpaperOverrides.forMode(darkTheme)
    ) generatedMiuix.copy(secondary = configured.secondary, onSecondary = configured.onSecondary)
        else generatedMiuix
    val material = alignMaterialSurfacesWithMiuix(
        configured, miuix, preserveMaterialAccentRoles = true,
    )
    return AppThemePalette(material, miuix, material.primary)
}
