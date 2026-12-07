package com.android.bilix.app.feature.settings

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsDiagnosticsPolicyTest {

    @Test
    fun `diagnostics only starts when no load is active or cached`() {
        assertTrue(
            shouldStartSettingsDiagnostics(
                loadState = SettingsDiagnosticsLoadState.NOT_LOADED,
                jobActive = false,
            )
        )
        assertFalse(
            shouldStartSettingsDiagnostics(
                loadState = SettingsDiagnosticsLoadState.LOADING,
                jobActive = true,
            )
        )
        assertFalse(
            shouldStartSettingsDiagnostics(
                loadState = SettingsDiagnosticsLoadState.LOADED,
                jobActive = false,
            )
        )
    }
}
