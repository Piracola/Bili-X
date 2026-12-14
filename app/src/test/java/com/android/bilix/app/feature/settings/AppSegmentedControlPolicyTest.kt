package com.android.bilix.app.feature.settings

import com.android.bilix.app.core.ui.components.resolveAppLiquidSegmentedControlSpec
import com.android.bilix.app.core.ui.components.resolveAppSegmentedLabelFontSizeSp
import com.android.bilix.app.core.ui.components.resolveAppSegmentedLiquidGlassRequest
import com.android.bilix.app.core.ui.components.shouldFillMaxWidthAppSegmentedControl
import com.android.bilix.app.core.ui.resolveMatchedLiquidIndicatorGeometry
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppSegmentedControlPolicyTest {
    @Test
    fun labelFontSizePreservesThemeScalingForCrowdedControls() {
        val base = com.android.bilix.app.core.theme.BiliMiuixTypography.labelLarge.fontSize
        val normal = com.android.bilix.app.core.ui.components.resolveAppSegmentedLabelFontSize(base, 5, 4)
        val enlarged = com.android.bilix.app.core.ui.components.resolveAppSegmentedLabelFontSize(base * 1.3f, 5, 4)
        assertEquals(normal.value * 1.3f, enlarged.value, 0.001f)
    }

    @Test
    fun defaultSettingsIndicatorUsesRoundedHeightAndLeavesRoomForPress() {
        val policy = resolveAppLiquidSegmentedControlSpec(
            itemCount = 2,
            hasExternalBackdrop = false,
        )

        assertEquals(66, policy.itemWidthDp)
        assertEquals(44, policy.heightDp)
        assertEquals(39, policy.indicatorHeightDp)
        assertEquals(15, policy.labelFontSizeSp)
        assertFalse(policy.liquidGlassEffectsEnabled)
        assertFalse(policy.tapPressRefractionEnabled)

        val geometry = resolveMatchedLiquidIndicatorGeometry(
            dockHeightDp = policy.heightDp.toFloat(),
            indicatorHeightDp = policy.indicatorHeightDp.toFloat(),
        )
        assertEquals(53.625f, geometry.pressedHeightDp, 0.0001f)
        assertEquals(1.375f, geometry.pressedScale, 0.0001f)
        assertEquals(
            9.625f,
            geometry.pressedHeightDp - policy.heightDp.toFloat(),
            0.0001f,
        )
        assertEquals(
            4.8125f,
            (geometry.pressedHeightDp - policy.heightDp.toFloat()) / 2f,
            0.0001f,
        )
        assertEquals(
            5,
            ceil((geometry.pressedHeightDp - policy.heightDp.toFloat()) / 2f).toInt(),
        )
        assertTrue(geometry.pressedHeightDp > policy.heightDp)
    }

    @Test
    fun denseSegmentLabelsShrinkFontAndPreferFillMaxWidth() {
        assertEquals(12f, resolveAppSegmentedLabelFontSizeSp(4, 4))
        assertEquals(13f, resolveAppSegmentedLabelFontSizeSp(3, 4))
        assertTrue(shouldFillMaxWidthAppSegmentedControl(4, 4))
        assertEquals(
            12,
            resolveAppLiquidSegmentedControlSpec(
                itemCount = 4,
                hasExternalBackdrop = false,
                longestLabelLength = 4,
            ).labelFontSizeSp,
        )
    }

    @Test
    fun liquidGlassRequestOnlyForForcedControlWithBackdrop() {
        assertNull(resolveAppSegmentedLiquidGlassRequest(true, false))
        assertEquals(true, resolveAppSegmentedLiquidGlassRequest(true, true))
        assertNull(resolveAppSegmentedLiquidGlassRequest(false, true))
    }
}
