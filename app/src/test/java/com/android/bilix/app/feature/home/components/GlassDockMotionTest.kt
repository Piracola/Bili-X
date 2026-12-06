package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.ui.motion.GlassMorphSprings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GlassDockMotionTest {
    @Test
    fun linkedDockChoosesOneDirectionForAllGeometryInTheSameTransaction() {
        assertTrue(!linkedDockMotionExpanding(LinkedDockPhase.Expanded, LinkedDockPhase.Compact))
        assertTrue(!linkedDockMotionExpanding(LinkedDockPhase.Expanded, LinkedDockPhase.Playback))
        assertTrue(linkedDockMotionExpanding(LinkedDockPhase.Compact, LinkedDockPhase.Expanded))
        assertTrue(linkedDockMotionExpanding(LinkedDockPhase.Playback, LinkedDockPhase.Search))
        assertTrue(!linkedDockMotionExpanding(LinkedDockPhase.Search, LinkedDockPhase.Playback))
    }

    @Test
    fun liquidGlassDockSeparatesHorizontalAndVerticalArcsWhileNativeKeepsSharedSpring() {
        val collapseX = glassDockHorizontalMorphSpring<Float>(glassEnabled = true, expanding = false)
        val collapseY = glassDockVerticalMorphSpring<Float>(glassEnabled = true, expanding = false)
        assertTrue(collapseX.stiffness > collapseY.stiffness)

        val expandX = glassDockHorizontalMorphSpring<Float>(glassEnabled = true, expanding = true)
        val expandY = glassDockVerticalMorphSpring<Float>(glassEnabled = true, expanding = true)
        assertTrue(expandY.stiffness > expandX.stiffness)

        val nativeX = glassDockHorizontalMorphSpring<Float>(glassEnabled = false, expanding = false)
        val nativeY = glassDockVerticalMorphSpring<Float>(glassEnabled = false, expanding = false)
        assertEquals(nativeX, nativeY)

        assertTrue(GlassMorphSprings.Expand.dampingRatio in 0.72f..0.80f)
        assertTrue(GlassMorphSprings.Return.dampingRatio in 0.72f..0.80f)
        assertTrue(GlassMorphSprings.DockExpandX.dampingRatio >= 0.85f)
        assertEquals(
            GlassMorphSprings.Expand.stiffness,
            glassTopTabCapsuleSpringSpec<Float>().stiffness,
            0.01f,
        )
    }
}
