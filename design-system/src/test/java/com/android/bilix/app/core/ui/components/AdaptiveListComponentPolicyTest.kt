package com.android.bilix.app.core.ui.components

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.android.bilix.app.core.theme.iOSBlue
import com.android.bilix.app.core.theme.iOSPurple
import com.android.bilix.app.core.theme.iOSRed
import com.android.bilix.app.core.ui.AppIconStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveListComponentPolicyTest {

    @Test
    fun `single list geometry uses native compact chrome`() {
        val spec = resolveAdaptiveListComponentVisualSpec()

        assertEquals(44, spec.searchBarHeightDp)
        assertEquals(13, spec.searchBarCornerRadiusDp)
        assertEquals(38, spec.iconContainerSizeDp)
        assertEquals(20, spec.iconGlyphSizeDp)
        assertEquals(16, spec.groupCornerRadiusDp)
        assertEquals(0.18f, spec.iconBackgroundAlpha, 0.0001f)
        assertEquals(0f, spec.dividerThicknessDp, 0.0001f)
        assertEquals(16, spec.dividerStartIndentDp)
        assertEquals(0, spec.groupTonalElevationDp)
    }

    @Test
    fun `single list row geometry uses native spacing`() {
        val spec = resolveAdaptiveListRowVisualSpec()

        assertEquals(16, spec.insideHorizontalPaddingDp)
        assertEquals(16, spec.insideVerticalPaddingDp)
        assertEquals(14, spec.trailingIconSizeDp)
        assertEquals(8, spec.trailingSpacingDp)
        assertEquals(56, spec.minTouchTargetHeightDp)
    }

    // 折叠后图标底色只有一份透传实现，MATERIAL3 中性化分支已不存在。
    @Test
    fun `semantic icon tint preserves each entry color`() {
        val colorScheme = darkColorScheme()

        assertEquals(
            iOSPurple,
            resolveAdaptiveSemanticIconTint(
                iconTint = iOSPurple,
                colorScheme = colorScheme,
            ),
        )
        assertEquals(
            iOSRed,
            resolveAdaptiveSemanticIconTint(
                iconTint = iOSRed,
                colorScheme = colorScheme,
            ),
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

    // 折叠后分组底色与搜索栏底色都统一到 upstream Miuix 容器角色。
    @Test
    fun `grouped settings and search use upstream container tones`() {
        val colorScheme = lightColorScheme(
            surfaceContainer = Color(0xFFF0EBF4),
            surfaceContainerLow = Color(0xFFF4F0F8),
            surfaceContainerHigh = Color(0xFFECE6F0)
        )

        assertEquals(
            colorScheme.surfaceContainer,
            resolveAdaptiveGroupContainerColor(colorScheme)
        )
        assertEquals(
            colorScheme.surfaceContainerHigh,
            resolveAdaptiveSearchBarContainerColor(colorScheme)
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
    fun `search always routes to the native miuix field`() {
        assertTrue(shouldUseNativeMiuixSearchBar())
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
                colorScheme = colorScheme,
                globalWallpaperVisible = true
            )
        )
        assertEquals(
            colorScheme.surfaceContainerHigh.copy(alpha = 0.48f),
            resolveAdaptiveSearchBarContainerColor(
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
