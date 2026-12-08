package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class AppTopChromePolicyTest {
    // 折叠后顶部 chrome 只有一套语义表现，两种 uiStyle 的差异已不存在。
    @Test
    fun topChromeKeepsSemanticUnderlineTreatment() {
        val policy = resolveAppTopChromePolicy()

        assertEquals(AppTopTabPresentation.MATERIAL_UNDERLINE, policy.tabPresentation)
        assertEquals(AppSemanticIconFamily.MATERIAL, policy.iconFamily)
    }
}
