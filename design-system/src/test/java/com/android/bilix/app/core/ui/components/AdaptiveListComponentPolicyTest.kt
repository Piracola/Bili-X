package com.android.bilix.app.core.ui.components

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.android.bilix.app.core.theme.AppUiStyle
import com.android.bilix.app.core.theme.iOSBlue
import com.android.bilix.app.core.theme.iOSGreen
import com.android.bilix.app.core.theme.iOSPurple
import com.android.bilix.app.core.theme.iOSRed
import com.android.bilix.app.core.theme.iOSSystemGray
import com.android.bilix.app.core.ui.AppIconStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveListComponentPolicyTest {

    @Test
    fun `material3 style should use more native material search and group geometry`() {
        val spec = resolveAdaptiveListComponentVisualSpec(AppUiStyle.MATERIAL3)

        assertEquals(48, spec.searchBarHeightDp)
        assertEquals(14, spec.searchBarCornerRadiusDp)
        assertEquals(40, spec.iconContainerSizeDp)
        assertEquals(22, spec.iconGlyphSizeDp)
        assertEquals(24, spec.groupCornerRadiusDp)
        assertEquals(0.14f, spec.iconBackgroundAlpha, 0.0001f)
        assertEquals(0f, spec.dividerThicknessDp, 0.0001f)
        assertEquals(18, spec.dividerStartIndentDp)
        assertEquals(3, spec.groupTonalElevationDp)
    }


    @Test
    fun `material3 style should use compact app authored list row spacing`() {
        val spec = resolveAdaptiveListRowVisualSpec(AppUiStyle.MATERIAL3)

        assertEquals(16, spec.insideHorizontalPaddingDp)
        assertEquals(12, spec.insideVerticalPaddingDp)
        assertEquals(16, spec.trailingIconSizeDp)
        assertEquals(8, spec.trailingSpacingDp)
        assertEquals(44, spec.minTouchTargetHeightDp)
    }


    @Test
    fun `material3 style should map all settings icon tints to neutral content`() {
        val colorScheme = darkColorScheme()

        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSBlue, AppUiStyle.MATERIAL3, colorScheme)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSGreen, AppUiStyle.MATERIAL3, colorScheme)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSPurple, AppUiStyle.MATERIAL3, colorScheme)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSRed, AppUiStyle.MATERIAL3, colorScheme)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSSystemGray, AppUiStyle.MATERIAL3, colorScheme)
        )
    }

    @Test
    fun `filled settings icons should use opaque containers and contrasting glyphs`() {
        val colorScheme = lightColorScheme(primary = Color(0xFF3366CC))

        assertEquals(
            1f,
            resolveAdaptivePreferenceIconBackgroundAlpha(
                treatment = AppPreferenceIconTreatment.FILLED,
                tonalAlpha = 0.14f,
            ),
        )
        assertEquals(
            colorScheme.onPrimary,
            resolveAdaptivePreferenceIconContentColor(colorScheme.primary, colorScheme),
        )
        assertEquals(
            Color.White,
            resolveAdaptivePreferenceIconContentColor(iOSBlue, colorScheme),
        )
        // AUTO（Miuix 默认）沿用调用方传入的入口色作为不透明容器底色。
        assertEquals(
            colorScheme.secondary,
            resolveAdaptivePreferenceIconContainerColor(
                iconTint = iOSBlue,
                semanticTint = colorScheme.secondary,
                treatment = AppPreferenceIconTreatment.FILLED,
                colorScheme = colorScheme,
            ),
        )
    }

    @Test
    fun `theme container icon style uses opaque primary container with on color glyphs`() {
        val colorScheme = lightColorScheme()

        assertEquals(
            colorScheme.primaryContainer,
            resolveAdaptivePreferenceIconContainerColor(
                iconTint = iOSBlue,
                semanticTint = colorScheme.primary,
                treatment = AppPreferenceIconTreatment.FILLED,
                iconStyle = AppIconStyle.THEME_CONTAINER,
                colorScheme = colorScheme,
            ),
        )
        assertEquals(
            1f,
            resolveAdaptivePreferenceIconBackgroundAlpha(
                treatment = AppPreferenceIconTreatment.FILLED,
                tonalAlpha = 0.14f,
                iconStyle = AppIconStyle.THEME_CONTAINER,
            ),
        )
        assertEquals(
            colorScheme.onPrimaryContainer,
            resolveAdaptivePreferenceIconContentColor(
                containerColor = colorScheme.primaryContainer,
                colorScheme = colorScheme,
                iconStyle = AppIconStyle.THEME_CONTAINER,
            ),
        )
        assertEquals(
            colorScheme.onPrimaryContainer,
            resolveAdaptivePreferenceIconGlyphColor(
                treatment = AppPreferenceIconTreatment.TONAL,
                iconStyle = AppIconStyle.THEME_CONTAINER,
                containerContentColor = colorScheme.onPrimaryContainer,
                semanticIconColor = colorScheme.primaryContainer,
            ),
        )
    }

    @Test
    fun `md3 standard icon style is monochrome without container`() {
        val colorScheme = lightColorScheme()

        assertEquals(
            Color.Transparent,
            resolveAdaptivePreferenceIconContainerColor(
                iconTint = iOSBlue,
                semanticTint = colorScheme.primary,
                treatment = AppPreferenceIconTreatment.FILLED,
                iconStyle = AppIconStyle.MD3_STANDARD,
                colorScheme = colorScheme,
            ),
        )
        assertEquals(
            0f,
            resolveAdaptivePreferenceIconBackgroundAlpha(
                treatment = AppPreferenceIconTreatment.FILLED,
                tonalAlpha = 0.14f,
                iconStyle = AppIconStyle.MD3_STANDARD,
            ),
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptivePreferenceIconContentColor(
                containerColor = Color.Transparent,
                colorScheme = colorScheme,
                iconStyle = AppIconStyle.MD3_STANDARD,
            ),
        )
        // 回归：MD3_STANDARD 容器色为 Transparent，glyph 必须落到
        // containerContentColor（onSurfaceVariant 单色），否则图标透明消失只剩文字。
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptivePreferenceIconGlyphColor(
                treatment = AppPreferenceIconTreatment.TONAL,
                iconStyle = AppIconStyle.MD3_STANDARD,
                containerContentColor = colorScheme.onSurfaceVariant,
                semanticIconColor = Color.Transparent,
            ),
        )
    }

    @Test
    fun `material3 style without dynamic color should collapse legacy accent tints to neutral content`() {
        val colorScheme = darkColorScheme()

        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSBlue, AppUiStyle.MATERIAL3, colorScheme, useSemanticAccentRoles = false)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSPurple, AppUiStyle.MATERIAL3, colorScheme, useSemanticAccentRoles = false)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSGreen, AppUiStyle.MATERIAL3, colorScheme, useSemanticAccentRoles = false)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSRed, AppUiStyle.MATERIAL3, colorScheme, useSemanticAccentRoles = false)
        )
        assertEquals(
            colorScheme.onSurfaceVariant,
            resolveAdaptiveSemanticIconTint(iOSSystemGray, AppUiStyle.MATERIAL3, colorScheme, useSemanticAccentRoles = false)
        )
    }

    @Test
    fun `miuix style should preserve colorful settings icon tints`() {
        val colorScheme = darkColorScheme()

        // Miuix 保留各入口自己的图标色，只有 Material 3 才统一中性内容色。
        assertEquals(
            iOSPurple,
            resolveAdaptiveSemanticIconTint(
                iconTint = iOSPurple,
                uiStyle = AppUiStyle.MIUIX,
                colorScheme = colorScheme,
            ),
        )
        assertEquals(
            iOSRed,
            resolveAdaptiveSemanticIconTint(
                iconTint = iOSRed,
                uiStyle = AppUiStyle.MIUIX,
                colorScheme = colorScheme,
            ),
        )
    }

    @Test
    fun `material3 style should use material container colors for grouped settings and search`() {
        val colorScheme = lightColorScheme(
            surfaceContainer = Color(0xFFF0EBF4),
            surfaceContainerLow = Color(0xFFF4F0F8),
            surfaceContainerHigh = Color(0xFFECE6F0)
        )

        assertEquals(
            colorScheme.surfaceContainerLow,
            resolveAdaptiveGroupContainerColor(
                uiStyle = AppUiStyle.MATERIAL3,
                colorScheme = colorScheme,
            )
        )
        assertEquals(
            colorScheme.surfaceContainerHigh,
            resolveAdaptiveSearchBarContainerColor(
                uiStyle = AppUiStyle.MATERIAL3,
                colorScheme = colorScheme,
            )
        )
    }

    @Test
    fun `miuix style should use upstream search container tone`() {
        val colorScheme = lightColorScheme(
            surfaceContainer = Color(0xFFF0EBF4),
            surfaceContainerLow = Color(0xFFF4F0F8),
            surfaceContainerHigh = Color(0xFFECE6F0)
        )

        assertEquals(
            colorScheme.surfaceContainer,
            resolveAdaptiveGroupContainerColor(
                uiStyle = AppUiStyle.MIUIX,
                colorScheme = colorScheme,
            )
        )
        assertEquals(
            colorScheme.surfaceContainerHigh,
            resolveAdaptiveSearchBarContainerColor(
                uiStyle = AppUiStyle.MIUIX,
                colorScheme = colorScheme,
            )
        )
    }

    @Test
    fun `search container honors explicit override and otherwise uses semantic default`() {
        val fallback = Color(0xFF242424)
        val explicit = Color(0xFF334455)

        assertEquals(
            fallback,
            resolveAdaptiveSearchBarContainerOverride(Color.Unspecified, fallback),
        )
        assertEquals(
            explicit,
            resolveAdaptiveSearchBarContainerOverride(explicit, fallback),
        )
    }

    @Test
    fun `miuix style should route search to miuix field`() {
        assertTrue(
            shouldUseNativeMiuixSearchBar(
                uiStyle = AppUiStyle.MIUIX
            )
        )
        assertFalse(
            shouldUseNativeMiuixSearchBar(
                uiStyle = AppUiStyle.MATERIAL3
            )
        )
    }

    @Test
    fun `global wallpaper should make default grouped settings translucent`() {
        val colorScheme = lightColorScheme(
            surfaceContainer = Color(0xFFF0EBF4),
            surfaceContainerLow = Color(0xFFF4F0F8),
            surfaceContainerHigh = Color(0xFFECE6F0)
        )

        assertEquals(
            colorScheme.surfaceContainer.copy(alpha = 0.84f),
            resolveAdaptiveGroupContainerColor(
                uiStyle = AppUiStyle.MIUIX,
                colorScheme = colorScheme,
                globalWallpaperVisible = true
            )
        )
        assertEquals(
            colorScheme.surfaceContainerLow.copy(alpha = 0.62f),
            resolveAdaptiveGroupContainerColor(
                uiStyle = AppUiStyle.MATERIAL3,
                colorScheme = colorScheme,
                globalWallpaperVisible = true
            )
        )
        assertEquals(
            colorScheme.surfaceContainerHigh.copy(alpha = 0.48f),
            resolveAdaptiveSearchBarContainerColor(
                uiStyle = AppUiStyle.MIUIX,
                colorScheme = colorScheme,
                globalWallpaperVisible = true
            )
        )
    }

    @Test
    fun `trailing preference value max width scales down proportionally on narrow rows`() {
        assertEquals(
            126,
            resolveAdaptivePreferenceValueMaxWidthPx(
                availableWidthPx = 300,
                defaultMaxWidthPx = 200,
                shortValueWidthPx = 48,
            ),
        )
        assertEquals(
            200,
            resolveAdaptivePreferenceValueMaxWidthPx(
                availableWidthPx = 900,
                defaultMaxWidthPx = 200,
                shortValueWidthPx = 48,
            ),
        )
        assertEquals(
            48,
            resolveAdaptivePreferenceValueMaxWidthPx(
                availableWidthPx = 64,
                defaultMaxWidthPx = 200,
                shortValueWidthPx = 48,
            ),
        )
        assertEquals(
            32,
            resolveAdaptivePreferenceValueMaxWidthPx(
                availableWidthPx = 32,
                defaultMaxWidthPx = 200,
                shortValueWidthPx = 48,
            ),
        )
    }
}
