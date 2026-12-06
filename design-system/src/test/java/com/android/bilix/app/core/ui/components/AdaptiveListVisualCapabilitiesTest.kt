package com.android.bilix.app.core.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.theme.AppUiStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveListVisualCapabilitiesTest {

    @Test
    fun `material3 capabilities preserve explicit chevron and md3 list item metrics`() {
        val capabilities = resolveAdaptiveListVisualCapabilities(AppUiStyle.MATERIAL3)

        assertTrue(capabilities.showExplicitActionChevron)
        assertEquals(40, capabilities.componentSpec.iconContainerSizeDp)
        // 与 MD3 ListItem 默认水平内边距对齐，不自成一派。
        assertEquals(16, capabilities.rowSpec.insideHorizontalPaddingDp)
        assertEquals(44, capabilities.rowSpec.minTouchTargetHeightDp)
    }

    @Test
    fun `miuix capabilities use native action affordance and native row height`() {
        val capabilities = resolveAdaptiveListVisualCapabilities(AppUiStyle.MIUIX)

        assertFalse(capabilities.showExplicitActionChevron)
        assertEquals(38, capabilities.componentSpec.iconContainerSizeDp)
        assertEquals(16, capabilities.rowSpec.insideHorizontalPaddingDp)
        // BasicComponent 的原生行高。
        assertEquals(56, capabilities.rowSpec.minTouchTargetHeightDp)
    }
}
