package com.android.bilix.app.feature.video.ambient

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AmbientFramePolicyTest {
    @Test fun samplePreservesLandscapePortraitAndSquareAspect() {
        assertEquals(96 to 54, ambientSampleSize(1920, 1080))
        assertEquals(54 to 96, ambientSampleSize(1080, 1920))
        assertEquals(96 to 96, ambientSampleSize(1, 1))
        assertEquals(1 to 96, ambientSampleSize(1, 10000))
    }

    @Test fun samplingIntervalKeepsStatusBarCadence() {
        // 动态画面下及时更新，静态或省电时降低频率。
        assertEquals(125L, ambientIntervalMs(saving = false, static = false))
        assertEquals(250L, ambientIntervalMs(saving = false, static = true))
        assertEquals(250L, ambientIntervalMs(saving = true, static = false))
        assertEquals(250L, ambientIntervalMs(saving = true, static = true))
        assertFalse(shouldSampleAmbientFrame(false, 2, 2))
        assertTrue(shouldSampleAmbientFrame(false, 3, 2))
    }

    @Test fun staticDetectionRecoversImmediatelyOnMotion() {
        val analyzer = AmbientFrameAnalyzer()
        val pixels = IntArray(96 * 54) { 0xff777777.toInt() }
        analyzer.analyze(pixels, 0)
        analyzer.analyze(pixels, 125)
        analyzer.analyze(pixels, 3125)
        assertTrue(analyzer.static)
        analyzer.analyze(IntArray(pixels.size) { 0xffffffff.toInt() }, 3250)
        assertFalse(analyzer.static)
    }
}
