package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class AppThemeRendererPolicyTest {

    @Test
    fun `liquid glass selects dedicated glass renderer on API 33 and above`() {
        assertEquals(
            AppThemeRenderer.LIQUID_GLASS,
            resolveAppThemeRenderer(liquidGlassEnabled = true, sdkInt = 33),
        )
        assertEquals(
            AppThemeRenderer.LIQUID_GLASS,
            resolveAppThemeRenderer(liquidGlassEnabled = true, sdkInt = 35),
        )
    }

    // 折叠后渲染线只剩 MIUIX / LIQUID_GLASS，MATERIAL3 渲染线已不存在。
    @Test
    fun `unsupported sdk or disabled glass falls back cleanly to native renderer`() {
        assertEquals(
            AppThemeRenderer.MIUIX,
            resolveAppThemeRenderer(liquidGlassEnabled = true, sdkInt = 32),
        )
        assertEquals(
            AppThemeRenderer.MIUIX,
            resolveAppThemeRenderer(liquidGlassEnabled = false, sdkInt = 34),
        )
    }
}
