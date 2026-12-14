package com.android.bilix.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ThemeColorSchemeCompletenessTest {
    private val seed = Color(0xFF007AFF)

    private fun reference(dark: Boolean, amoled: Boolean = false) = dynamicColorScheme(
        seedColor = seed,
        isDark = dark,
        isAmoled = amoled,
        style = PaletteStyle.TonalSpot,
        specVersion = ColorSpec.SpecVersion.SPEC_2021,
        contrastLevel = 0.0,
    )

    private fun assertRoles(scheme: ColorScheme, dark: Boolean) {
        val baseline = if (dark) darkColorScheme() else lightColorScheme()
        val unspecified = materialRoles(scheme).filterValues { it == Color.Unspecified }
        assertTrue(unspecified.isEmpty(), "未指定颜色的角色 ${unspecified.keys}")
        assertNotEquals(baseline.primary, scheme.primary)
        assertNotEquals(baseline.secondary, scheme.secondary)
        assertNotEquals(baseline.tertiary, scheme.tertiary)
        assertEquals(Color.Black, scheme.scrim)
        assertNotEquals(seed, scheme.surfaceTint)
        with(scheme) {
            for ((text, fill) in listOf(
                onPrimary to primary, onPrimaryContainer to primaryContainer,
                onSecondary to secondary, onSecondaryContainer to secondaryContainer,
                onTertiary to tertiary, onTertiaryContainer to tertiaryContainer,
                onError to error, onErrorContainer to errorContainer,
                onBackground to background, onSurface to surface, onSurfaceVariant to surfaceVariant,
            )) {
                assertTrue(calculateContrastRatio(text, fill) >= ACCESSIBLE_TEXT_MIN_CONTRAST, "$text / $fill")
            }
        }
    }

    private fun assertCustomScheme(dark: Boolean, amoled: Boolean = false): ColorScheme {
        val actual = createBiliPaiStyleColorScheme(
            seedColor = seed,
            darkTheme = dark,
            amoledDarkTheme = amoled,
            paletteStyle = PaletteStyle.TonalSpot,
            colorSpec = ColorSpec.SpecVersion.SPEC_2021,
        )
        // 黑白和错误色可能与默认值相同。按角色名与独立生成的调色板核对。
        val expected = enforceDynamicTextContrast(reference(dark, amoled))
        assertEquals(materialRoles(expected), materialRoles(actual))
        assertRoles(actual, dark)
        return actual
    }

    private fun assertSurfaceContainerOrdered(scheme: ColorScheme, label: String) {
        val lightOrder = listOf(
            scheme.surfaceContainerLowest.luminance(),
            scheme.surfaceContainerLow.luminance(),
            scheme.surfaceContainer.luminance(),
            scheme.surfaceContainerHigh.luminance(),
            scheme.surfaceContainerHighest.luminance(),
        )
        val monotonic = lightOrder.zipWithNext().all { (a, b) -> a > b } ||
            lightOrder.zipWithNext().all { (a, b) -> a < b }
        assertTrue(monotonic, "$label surfaceContainer 五级必须单调递进,实际=$lightOrder")
    }

    @Test
    fun `custom seed md3 light scheme explicitly sets all roles`() {
        assertSurfaceContainerOrdered(assertCustomScheme(dark = false), "自定义种子 MD3 light")
    }

    @Test
    fun `custom seed md3 dark scheme explicitly sets all roles`() {
        assertSurfaceContainerOrdered(assertCustomScheme(dark = true), "自定义种子 MD3 dark")
    }

    @Test
    fun `custom seed md3 amoled scheme explicitly sets all roles`() {
        val scheme = assertCustomScheme(dark = true, amoled = true)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
    }

    @Test
    fun `materialkolor dynamic scheme generates all roles for light and dark`() {
        for (dark in listOf(false, true)) {
            val scheme = reference(dark)
            assertRoles(scheme, dark)
            assertSurfaceContainerOrdered(scheme, "materialkolor dark=$dark")
        }
    }
}
