package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.ui.motion.AppMotionEasing
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeTopTabMotionSpecTest {
    @Test
    fun iosCapsule_usesSharedReversibleMorphCurve() {
        val spec = iosTopTabCapsuleMotionSpec<Float>()

        assertEquals(260, spec.durationMillis)
        assertEquals(AppMotionEasing.IosEaseInOut, spec.easing)
    }
}
