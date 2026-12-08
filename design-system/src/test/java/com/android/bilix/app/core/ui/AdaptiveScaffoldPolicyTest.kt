package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdaptiveScaffoldPolicyTest {

    // 折叠后只剩 Miuix scaffold 一条路径，MATERIAL3_SCAFFOLD 分支已不存在。
    @Test
    fun singleRenderer_routesToMiuixScaffoldWithPopupHost() {
        assertEquals(
            AdaptiveScaffoldRenderer.MIUIX_SCAFFOLD_WITH_POPUP_HOST,
            resolveAdaptiveScaffoldRenderer()
        )
        assertTrue(
            shouldMountMiuixPopupHostOnAdaptiveScaffold()
        )
    }
}
