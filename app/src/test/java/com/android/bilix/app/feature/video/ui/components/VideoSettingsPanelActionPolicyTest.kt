package com.android.bilix.app.feature.video.ui.components

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VideoSettingsPanelActionPolicyTest {

    @Test
    fun nonGlassMiuixPanelUsesSemanticSpacingWithoutChangingLegacySpecs() {
        val miuixNonGlass = resolveVideoSettingsPanelVisualSpec(
            usesTonalContainerTreatment = false,
            useMiuixNonGlassPresentation = true,
        )
        assertEquals(16.dp, miuixNonGlass.rowHorizontalPadding)
        assertEquals(12.dp, miuixNonGlass.rowVerticalPadding)
        assertEquals(20.dp, miuixNonGlass.iconSize)
        assertEquals(12.dp, miuixNonGlass.iconGap)
        assertEquals(36.dp, miuixNonGlass.chipHeight)
        assertEquals(10.dp, miuixNonGlass.chipCornerRadius)
        assertEquals(12.dp, miuixNonGlass.chipHorizontalPadding)
        assertEquals(9.dp, miuixNonGlass.chipSpacing)

        val legacyTonal = resolveVideoSettingsPanelVisualSpec(
            usesTonalContainerTreatment = true,
            useMiuixNonGlassPresentation = false,
        )
        assertEquals(13.dp, legacyTonal.chipHorizontalPadding)
        assertEquals(7.dp, legacyTonal.chipSpacing)

        val legacyMaterial = resolveVideoSettingsPanelVisualSpec(
            usesTonalContainerTreatment = false,
            useMiuixNonGlassPresentation = false,
        )
        assertEquals(14.dp, legacyMaterial.rowVerticalPadding)
        assertEquals(24.dp, legacyMaterial.iconSize)
        assertEquals(16.dp, legacyMaterial.iconGap)
        assertEquals(8.dp, legacyMaterial.chipSpacing)
    }

    @Test
    fun compactPhone_usesDenseScrollablePills() {
        val policy = resolveVideoSettingsPanelActionPolicy(widthDp = 393)

        assertEquals(10, policy.rowItemSpacingDp)
        assertEquals(46, policy.pillHeightDp)
        assertEquals(116, policy.pillMinWidthDp)
        assertEquals(18, policy.pillIconSizeDp)
        assertEquals(14, policy.pillHorizontalPaddingDp)
    }

    @Test
    fun mediumTablet_expandsPillTargets() {
        val policy = resolveVideoSettingsPanelActionPolicy(widthDp = 720)

        assertEquals(12, policy.rowItemSpacingDp)
        assertEquals(48, policy.pillHeightDp)
        assertEquals(126, policy.pillMinWidthDp)
        assertEquals(18, policy.pillIconSizeDp)
        assertEquals(16, policy.pillHorizontalPaddingDp)
    }

    @Test
    fun expandedTablet_usesLargestPillTier() {
        val policy = resolveVideoSettingsPanelActionPolicy(widthDp = 1024)

        assertEquals(12, policy.rowItemSpacingDp)
        assertEquals(50, policy.pillHeightDp)
        assertEquals(136, policy.pillMinWidthDp)
        assertEquals(19, policy.pillIconSizeDp)
        assertEquals(16, policy.pillHorizontalPaddingDp)
    }
}
