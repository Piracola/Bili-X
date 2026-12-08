package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Asserts the shared adaptive primitives expose the single Miuix renderer decision
 * so feature screens keep one look without primitive call sites changing.
 */
class PrimitivePresetCoverageTest {

    @Test
    fun dialogActionLayoutPolicy_isConstantAfterIosMigration() {
        // 2B 迁移：iOS 全宽铺满操作区行为已随单向迁移删除，布局政策收敛为常量。
        assertEquals(false, resolveDialogActionLayoutPolicy().expandToContainer)
    }

    // PresetPrimitiveRenderer 已随两值模型折叠删除，只保留现存唯一圆角路径。
    @Test
    fun adaptiveBottomSheetVisual_usesSinglePillRadius() {
        val spec = resolveAdaptiveBottomSheetVisualSpec()

        assertEquals(22, spec.cornerRadiusDp)
        assertTrue(spec.useMaterialDragHandle)
    }
}
