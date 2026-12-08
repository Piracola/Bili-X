package com.android.bilix.app.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AdaptiveListVisualCapabilitiesTest {

    // 折叠后能力表只剩一套：不再有 MATERIAL3 的显式 chevron 与 40dp 图标容器。
    @Test
    fun `capabilities use native action affordance and native row height`() {
        val capabilities = resolveAdaptiveListVisualCapabilities()

        assertFalse(capabilities.showExplicitActionChevron)
        assertEquals(38, capabilities.componentSpec.iconContainerSizeDp)
        assertEquals(16, capabilities.rowSpec.insideHorizontalPaddingDp)
        // BasicComponent 的原生行高。
        assertEquals(56, capabilities.rowSpec.minTouchTargetHeightDp)
    }
}
