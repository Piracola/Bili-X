package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContentCardSurfacePolicyTest {

    // 折叠后内容卡表面只剩一份规格：色调容器 + 细描边。
    @Test
    fun contentCardsUseTokenSurfaceAndFlatElevation() {
        val spec = AppContentCardSurface
        assertTrue(spec.usesTonalContainerTreatment)
        assertEquals(ContainerLevel.Card, spec.cornerLevel)
        assertEquals(0.8f, spec.borderWidthDp)
        assertEquals(0.22f, spec.borderAlpha)
        assertEquals(0f, spec.tonalElevationDp)
        assertEquals(0f, spec.shadowElevationDp)
    }
}
