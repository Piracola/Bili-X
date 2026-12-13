package com.android.bilix.app.core.ui.transition

import com.android.bilix.app.core.ui.adaptive.MotionTier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationBlurBlendTest {
    @Test
    fun smallGestureChangesVaryBlendContinuouslyWithoutChangingEffectRadius() {
        for (light in listOf(false, true)) {
            val full = resolveNavigationBlurBlendFrame(1f, isLightBackground = light, sdkInt = 35)
            assertTrue(full.radiusPx > 0f)
            assertEquals(1f, full.alpha)
            // 细小手势变化直接改变混合权重，不再等待半径跨过量化阈值。
            val before = resolveNavigationBlurBlendFrame(0.0714f, isLightBackground = light, sdkInt = 35)
            val after = resolveNavigationBlurBlendFrame(0.0715f, isLightBackground = light, sdkInt = 35)
            assertEquals(0.0001f, after.alpha - before.alpha, 0.000001f)
            assertEquals(full.radiusPx, before.radiusPx)
            assertEquals(full.radiusPx, after.radiusPx)
            assertEquals(0f, resolveNavigationBlurBlendFrame(0f, isLightBackground = light, sdkInt = 35).alpha)
        }
    }

    @Test
    fun reducedMotionAndOlderSystemsKeepTheClearPathAndOvershootStaysBounded() {
        for (frame in listOf(
            resolveNavigationBlurBlendFrame(1f, motionTier = MotionTier.Reduced, sdkInt = 35),
            resolveNavigationBlurBlendFrame(1f, sdkInt = 30),
            resolveNavigationBlurBlendFrame(-0.1f, sdkInt = 35),
        )) {
            assertEquals(0f, frame.alpha)
            assertEquals(0f, frame.radiusPx)
        }
        assertEquals(1f, resolveNavigationBlurBlendFrame(1.1f, sdkInt = 35).alpha)
    }

    @Test
    fun quantizedNavigationBlurScalesWithDensityAndKeepsFullOpacityAboveMinimumStep() {
        val density = 3f
        val midDark = resolveQuantizedNavigationBlurBlendFrame(
            progress = 0.8f,
            density = density,
            isLightBackground = false,
            sdkInt = 35,
        )
        assertEquals(1f, midDark.alpha)
        assertEquals(42f, midDark.radiusPx)

        val fullDark = resolveQuantizedNavigationBlurBlendFrame(
            progress = 1f,
            density = density,
            isLightBackground = false,
            sdkInt = 35,
        )
        assertEquals(1f, fullDark.alpha)
        assertEquals(54f, fullDark.radiusPx)

        val tail = resolveQuantizedNavigationBlurBlendFrame(
            progress = 0.05f,
            density = density,
            isLightBackground = false,
            sdkInt = 35,
        )
        assertEquals(6f, tail.radiusPx)
        assertTrue(tail.alpha in 0.4f..0.5f)

        val reduced = resolveQuantizedNavigationBlurBlendFrame(
            progress = 0.8f,
            density = density,
            motionTier = MotionTier.Reduced,
            sdkInt = 35,
        )
        assertEquals(0f, reduced.alpha)
        assertEquals(0f, reduced.radiusPx)
    }

    @Test
    fun sharedContainerKeepsItsWiderStepAndFullDensityRange() {
        fun frame(progress: Float, density: Float) = resolveQuantizedNavigationBlurBlendFrame(
            progress = progress,
            density = density,
            profile = NavigationBlurProfile.SharedContainer,
            sdkInt = 35,
        )

        assertEquals(0f, frame(0f, 3f).radiusPx)
        val tail = frame(0.1f, 3f)
        assertEquals(12f, tail.radiusPx)
        assertEquals(0.45f, tail.alpha, 0.0001f)
        val mid = frame(0.8f, 3f)
        assertEquals(48f, mid.radiusPx)
        assertEquals(1f, mid.alpha)
        assertEquals(12f, frame(1f, 0.75f).radiusPx)
        assertEquals(80f, frame(1f, 5f).radiusPx)
        assertEquals(0f, frame(Float.NaN, 3f).alpha)
    }
}
