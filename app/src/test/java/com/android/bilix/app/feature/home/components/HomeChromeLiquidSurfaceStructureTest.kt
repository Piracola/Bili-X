package com.android.bilix.app.feature.home.components

import kotlin.io.path.readText
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeChromeLiquidSurfaceStructureTest {
    @Test
    fun `top tab indicator reuses bottom bar idle backdrop policy`() {
        assertFalse(
            shouldRenderBottomBarIndicatorBackdrop(
                glassEnabled = true,
                hasContentBackdrop = true,
                indicatorProgress = 0f,
                isTransitionRunning = false,
                isBottomBarInteractionActive = false,
                allowIdleGlassEffect = false,
                allowTransitionIndicatorPulse = false
            )
        )
    }
}
