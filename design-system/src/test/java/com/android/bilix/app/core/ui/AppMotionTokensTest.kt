package com.android.bilix.app.core.ui

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.unit.IntOffset

import com.android.bilix.app.core.theme.AppNativeChromeTokens
import com.android.bilix.app.core.ui.motion.AppMotionTokens
import com.android.bilix.app.core.ui.motion.AppMotionEasing
import com.android.bilix.app.core.ui.motion.iosMorphTween
import com.android.bilix.app.core.ui.motion.navigationSlideSpring
import com.android.bilix.app.core.ui.motion.pullRefreshReleaseSpring
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppMotionTokensTest {

    @Test
    fun iosMorphSpec_usesSharedAppleEaseInOutCurve() {
        val spec = iosMorphTween<Float>(260)

        assertEquals(260, spec.durationMillis)
        assertEquals(AppMotionEasing.IosEaseInOut, spec.easing)
    }

    // 折叠后只剩一份动效基准，原先 MATERIAL3 的 200ms 分支已不存在。
    @Test
    fun standardSpec_isTween180ms() {
        val spec = AppMotionTokens.standardSpec<Float>()
        val tween = spec as? TweenSpec<Float>
            ?: error("expected TweenSpec, got ${'$'}{spec::class.simpleName}")
        assertEquals(180, tween.durationMillis)
        assertEquals(com.android.bilix.app.core.ui.motion.AppMotionEasing.Continuity, tween.easing)
    }

    @Test
    fun emphasizedSpec_isTween240ms() {
        val spec = AppMotionTokens.emphasizedSpec<Float>()
        val tween = spec as? TweenSpec<Float>
            ?: error("expected TweenSpec, got ${'$'}{spec::class.simpleName}")
        assertEquals(240, tween.durationMillis)
        assertEquals(com.android.bilix.app.core.ui.motion.AppMotionEasing.EmphasizedEnter, tween.easing)
    }

    @Test
    fun spatialSpec_keepsSharedElementSpringParameters() {
        val spec = AppMotionTokens.spatialSpec<androidx.compose.ui.geometry.Rect>()
        val spring = spec as? SpringSpec<androidx.compose.ui.geometry.Rect>
            ?: error("expected SpringSpec, got ${'$'}{spec::class.simpleName}")

        assertEquals(0.82f, spring.dampingRatio, "spatial damping")
        assertEquals(380f, spring.stiffness, "spatial stiffness")
    }

    @Test
    fun chromeTokens_exposeMotionMillis() {
        assertEquals(180, AppNativeChromeTokens.motionStandardMillis)
        assertEquals(240, AppNativeChromeTokens.motionEmphasizedMillis)
    }

    @Test
    fun bottomSheetSlideSpec_usesStandardTween() {
        val spec = AppMotionTokens.bottomSheetSlideSpec<Int>()
        val tween = spec as? TweenSpec<Int>
            ?: error("expected TweenSpec, got ${'$'}{spec::class.simpleName}")
        assertEquals(180, tween.durationMillis)
    }

    @Test
    fun pullRefreshReleaseSpring_usesTightDampingForSmallRebound() {
        val spring = pullRefreshReleaseSpring()

        assertTrue(spring.dampingRatio >= 0.94f, "pull refresh release should not visibly bounce")
        assertTrue(spring.stiffness >= 480f, "pull refresh release should settle quickly")
    }

    @Test
    fun navigationSlideSpring_scalesStiffnessWithTargetDuration() {
        val fast = navigationSlideSpring(durationMillis = 220)
        val standard = navigationSlideSpring(durationMillis = 300)
        val slow = navigationSlideSpring(durationMillis = 350)

        assertEquals(1f, fast.dampingRatio)
        assertTrue(fast.stiffness > standard.stiffness)
        assertTrue(standard.stiffness > slow.stiffness)
        assertTrue(fast.stiffness >= 1_700f)
        assertTrue(standard.stiffness >= 900f)
        assertEquals(700f, slow.stiffness)
        assertEquals(IntOffset(1, 1), slow.visibilityThreshold)
    }
}
