package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.store.LiquidGlassMode
import com.android.bilix.app.core.store.LiquidGlassStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class LiquidGlassTuningTest {

    @Test
    fun `sukisu style keeps the original value one slot`() {
        assertEquals(LiquidGlassStyle.SUKISU, LiquidGlassStyle.fromValue(1))
    }

    @Test
    fun `default tuning keeps the balanced material recipe`() {
        val tuning = resolveLiquidGlassTuning()

        assertEquals(LiquidGlassMode.BALANCED, tuning.mode)
        assertEquals(0.5f, tuning.progress, 0.0001f)
        assertEquals(4f, tuning.backdropBlurRadius, 0.0001f)
        assertEquals(0.40f, tuning.surfaceAlpha, 0.0001f)
        assertEquals(1.5f, tuning.saturation, 0.0001f)
        assertEquals(24f, tuning.refractionAmount, 0.0001f)
        assertEquals(24f, tuning.refractionHeight, 0.0001f)
        assertEquals(0.28f, tuning.indicatorTintAlpha, 0.0001f)
        assertEquals(0.12648f, tuning.contentReadabilityScrimAlpha, 0.0001f)
        assertEquals(0f, tuning.shellChromaticAberrationAmount, 0.0001f)
        assertEquals(0.5f, resolveLiquidGlassIndicatorChromaticAberration(tuning), 0.0001f)
    }
}
