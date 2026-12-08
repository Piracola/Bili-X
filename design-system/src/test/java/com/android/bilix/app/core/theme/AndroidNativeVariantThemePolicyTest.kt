package com.android.bilix.app.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AndroidNativeVariantThemePolicyTest {

    // 折叠后不再按 uiStyle 选字阶：两套 Typography 必须保持同一份相对字号规格。
    @Test
    fun themeTextSupportsRelativeSizingAcrossMaterials() {
        for (typography in listOf(Md3Typography, BiliMiuixTypography)) {
            for (preset in AppFontSizePreset.entries) {
                val styles = typography.scaled(preset.multiplier).let { scaled ->
                    listOf(
                        scaled.displayLarge, scaled.displayMedium, scaled.displaySmall,
                        scaled.headlineLarge, scaled.headlineMedium, scaled.headlineSmall,
                        scaled.titleLarge, scaled.titleMedium, scaled.titleSmall,
                        scaled.bodyLarge, scaled.bodyMedium, scaled.bodySmall,
                        scaled.labelLarge, scaled.labelMedium, scaled.labelSmall,
                    )
                }
                for (style in styles) {
                    // 页面会直接缩放行高；未指定单位会在这里复现崩溃。
                    assertTrue((style.fontSize * 0.9f).isSp)
                    assertTrue((style.lineHeight * 0.9f).isSp)
                    assertTrue((style.letterSpacing * 0.9f).isSp)
                }
            }
        }
    }

    // 原生 chrome 只剩一份 token 表：MATERIAL3 的 24dp/300ms/48dp 分支已不存在。
    @Test
    fun singleChromeTokens_exposeNativeGeometry() {
        assertEquals(20, AppNativeChromeTokens.containerCornerRadiusDp)
        assertEquals(22, AppNativeChromeTokens.pillCornerRadiusDp)
        assertEquals(44, AppNativeChromeTokens.rowMinTouchTargetDp)
        assertEquals(0, AppNativeChromeTokens.tonalSurfaceElevationDp)
        assertEquals(1f, AppNativeChromeTokens.motionScale)
    }

    @Test
    fun md3Shapes_matchOfficialMaterial3Defaults() {
        val expected = Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )

        assertEquals(expected, Md3Shapes)
        assertEquals(Shapes(), Md3Shapes)
    }

    // Miuix 对齐后的形状槽位是独立的一套值，不与 Md3Shapes 共用实例。
    @Test
    fun miuixAlignedShapes_useTheirOwnTonalStepScale() {
        val expected = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )

        assertEquals(expected, MiuixAlignedShapes)
    }
}
