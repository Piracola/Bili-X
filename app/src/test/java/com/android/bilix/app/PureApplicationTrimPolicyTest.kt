package com.android.bilix.app

import android.content.ComponentCallbacks2
import com.android.bilix.app.app.PureApplicationRuntimeConfig
import com.android.bilix.app.core.lifecycle.resolveBackgroundMemoryTrimPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PureApplicationTrimPolicyTest {

    @Test
    fun `ui hidden should leave caches untouched for a fast foreground return`() {
        val plan = resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        assertEquals(null, plan.imageCacheTrimLevel)
        assertFalse(plan.clearImageMemoryCache)
        assertFalse(plan.releaseDerivedCaches)
        assertFalse(plan.releaseIdleNetworkConnections)
    }

    @Test
    fun `low memory levels should forward trim pressure to image cache`() {
        assertEquals(
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW,
            resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW).imageCacheTrimLevel
        )
        assertEquals(
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL,
            resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL).imageCacheTrimLevel
        )
        assertEquals(
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND,
            resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_COMPLETE).imageCacheTrimLevel
        )
    }

    @Test
    fun `background pressure should clear image memory cache`() {
        assertEquals(
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND,
            resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND).imageCacheTrimLevel
        )
        assertEquals(
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND,
            resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_MODERATE).imageCacheTrimLevel
        )
        assertTrue(resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND).clearImageMemoryCache)
        assertTrue(resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_MODERATE).clearImageMemoryCache)
        assertFalse(resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN).clearImageMemoryCache)
    }

    @Test
    fun `non pressure trim levels should not touch image cache`() {
        assertEquals(
            null,
            resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE).imageCacheTrimLevel
        )
    }

    @Test
    fun `derived caches and idle connections only follow real background pressure`() {
        listOf(
            ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN,
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE,
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        ).forEach { level ->
            val plan = resolveBackgroundMemoryTrimPlan(level)
            assertFalse("level=$level", plan.releaseDerivedCaches)
            assertFalse("level=$level", plan.releaseIdleNetworkConnections)
        }

        listOf(
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL,
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND,
            ComponentCallbacks2.TRIM_MEMORY_MODERATE,
            ComponentCallbacks2.TRIM_MEMORY_COMPLETE
        ).forEach { level ->
            val plan = resolveBackgroundMemoryTrimPlan(level)
            assertTrue("level=$level", plan.releaseDerivedCaches)
            assertTrue("level=$level", plan.releaseIdleNetworkConnections)
        }
    }

    @Test
    fun `image memory cache percent uses lower background friendly budget`() {
        assertEquals(0.10, PureApplicationRuntimeConfig.resolveImageMemoryCachePercent(), 0.0001)
    }

    @Test
    fun `image cache retains proportional budget on modest heaps`() {
        val heapBytes = 256L * 1024 * 1024
        assertEquals(
            (heapBytes * 0.10).toLong(),
            PureApplicationRuntimeConfig.resolveImageMemoryCacheMaxBytes(256, false)
        )
    }

    @Test
    fun `large heaps cannot grow image cache beyond absolute budget`() {
        assertEquals(
            96L * 1024 * 1024,
            PureApplicationRuntimeConfig.resolveImageMemoryCacheMaxBytes(2048, false)
        )
        assertEquals(
            32L * 1024 * 1024,
            PureApplicationRuntimeConfig.resolveImageMemoryCacheMaxBytes(1024, true)
        )
        assertTrue(PureApplicationRuntimeConfig.resolveImageMemoryCacheMaxBytes(0, true) > 0L)
    }

    @Test
    fun `background memory pressure should notify player heavy optimization`() {
        val runningLow = resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
        val background = resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)
        val uiHidden = resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        val runningModerate = resolveBackgroundMemoryTrimPlan(ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE)
        assertTrue(runningLow.notifyPlayerHeavyOptimization)
        assertTrue(background.notifyPlayerHeavyOptimization)
        assertFalse(uiHidden.notifyPlayerHeavyOptimization)
        assertFalse(runningModerate.notifyPlayerHeavyOptimization)
    }
}
