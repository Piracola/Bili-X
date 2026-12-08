package com.android.bilix.app.core.ui.components

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppPrimitiveRendererPolicyTest {

    // 折叠后文本框策略只看玻璃与前后缀，不再按 uiStyle 分叉。
    @Test
    fun outlinedTextFieldKeepsMiuixWithPrefixOrSuffix() {
        assertTrue(
            shouldUseMiuixOutlinedTextField(
                hasPrefix = false,
                hasSuffix = false,
            )
        )
        assertTrue(
            shouldUseMiuixOutlinedTextField(
                hasPrefix = true,
                hasSuffix = false,
                liquidGlassEnabled = false,
            )
        )
        assertTrue(shouldUseMiuixOutlinedTextField(hasPrefix = true, hasSuffix = true))
        assertFalse(shouldUseMiuixOutlinedTextField(hasPrefix = true, hasSuffix = false, liquidGlassEnabled = true))
        assertTrue(shouldUseMiuixOutlinedTextField(hasPrefix = false, hasSuffix = false, liquidGlassEnabled = true))
    }

    @Test
    fun actionPrimitivesAlwaysUseMiuix() {
        assertTrue(shouldUseMiuixActionPrimitive())
        @Suppress("DEPRECATION")
        assertTrue(shouldUseMiuixNonGlassActionPrimitive(liquidGlassEnabled = true))
        @Suppress("DEPRECATION")
        assertTrue(shouldUseMiuixNonGlassActionPrimitive(liquidGlassEnabled = false))
    }

    @Test
    fun chipsUsePrimaryToneOnlyWhenSelected() {
        assertEquals(AppMiuixActionTone.PRIMARY, resolveMiuixChipActionTone(selected = true))
        assertEquals(AppMiuixActionTone.SECONDARY, resolveMiuixChipActionTone(selected = false))
    }

    @Test
    fun nonGlassChipMetricsStayCompactInsteadOfOfficialButtonSize() {
        val metrics = resolveMiuixNonGlassChipMetrics()
        assertEquals(36, metrics.minHeightDp)
        assertEquals(52, metrics.minWidthDp)
        assertEquals(10, metrics.cornerRadiusDp)
        assertEquals(12, metrics.horizontalPaddingDp)
        assertEquals(8, metrics.iconGapDp)
    }

    @Test
    fun fabUsesOfficialSixtyAndSmallStaysAtTouchMinimum() {
        assertEquals(60, resolveMiuixFabMinSizeDp(small = false))
        assertEquals(48, resolveMiuixFabMinSizeDp(small = true))
    }

    @Test
    fun fabDefaultMaterialContainerRemapsToMiuixContainer() {
        val materialDefault = Color(0xFF123456)
        val custom = Color(0xFFABCDEF)
        val miuixDefaultContainer = Color(0xFF111111)
        assertEquals(
            miuixDefaultContainer,
            resolveMiuixFabContainerColor(
                requested = materialDefault,
                defaultMaterialContainer = materialDefault,
                miuixDefaultContainer = miuixDefaultContainer,
            ),
        )
        assertEquals(
            custom,
            resolveMiuixFabContainerColor(
                requested = custom,
                defaultMaterialContainer = materialDefault,
                miuixDefaultContainer = miuixDefaultContainer,
            ),
        )
    }
}
