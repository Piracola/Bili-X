package com.android.bilix.app.core.store

import kotlin.test.Test
import kotlin.test.assertTrue

class TelemetryDefaultsPolicyTest {

    @Test
    fun analyticsAndCrashTrackingAreEnabledByDefault() {
        assertTrue(DEFAULT_CRASH_TRACKING_ENABLED)
        assertTrue(DEFAULT_ANALYTICS_ENABLED)
    }
}
