package com.android.bilix.app.feature.agreement

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserAgreementTelemetryPolicyTest {

    @Test
    fun resolveInitialChoice_usesDefaultsWhenUnset() {
        val choice = resolveInitialUserAgreementTelemetryChoice(
            storedCrashTracking = null,
            storedAnalytics = null,
        )

        assertEquals(
            UserAgreementTelemetryChoice(
                crashTrackingEnabled = true,
                analyticsEnabled = true,
            ),
            choice,
        )
    }

    @Test
    fun resolveInitialChoice_preservesExistingOptOutOnRePrompt() {
        val choice = resolveInitialUserAgreementTelemetryChoice(
            storedCrashTracking = false,
            storedAnalytics = false,
        )

        assertFalse(choice.crashTrackingEnabled)
        assertFalse(choice.analyticsEnabled)
    }

    @Test
    fun shouldEnableStartupTelemetry_requiresAgreementAcceptance() {
        assertFalse(shouldEnableStartupTelemetry(agreementAccepted = false, preferenceEnabled = true))
        assertFalse(shouldEnableStartupTelemetry(agreementAccepted = false, preferenceEnabled = false))
        assertFalse(shouldEnableStartupTelemetry(agreementAccepted = true, preferenceEnabled = false))
        assertTrue(shouldEnableStartupTelemetry(agreementAccepted = true, preferenceEnabled = true))
    }
}
