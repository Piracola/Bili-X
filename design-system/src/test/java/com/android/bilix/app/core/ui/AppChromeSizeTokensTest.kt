package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class AppChromeSizeTokensTest {

    // 折叠后胶囊 chrome 只剩一份 Miuix 基准，MATERIAL3 的分支已不存在。
    @Test
    fun `compact capsules share the action size while keeping native proportions`() {
        val spec = AppCompactCapsuleChrome
        assertEquals(44, spec.primaryHeightDp)
        assertEquals(40, spec.secondaryButtonSizeDp)
        assertEquals(13, spec.primaryCornerRadiusDp)
        assertEquals(12, spec.secondaryButtonCornerRadiusDp)
    }
}
