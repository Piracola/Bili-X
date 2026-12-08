package com.android.bilix.app.core.ui.components

import com.android.bilix.app.core.ui.AppIconStyle
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppPreferenceIconVisualsTest {
    @Test
    fun `explicit neutral styles cannot be overridden by the settings color provider`() {
        for (style in listOf(AppIconStyle.THEME_CONTAINER, AppIconStyle.MD3_STANDARD)) {
            assertFalse(resolveUsesColorfulPreferenceIcons(style, settingsScope = true))
        }
    }

    @Test
    fun `explicit colorful choices apply globally while auto preserves native settings scope`() {
        for (style in listOf(AppIconStyle.SOFT_COLORFUL, AppIconStyle.VIVID_COLORFUL)) {
            assertTrue(resolveUsesColorfulPreferenceIcons(style, settingsScope = false))
        }
        assertTrue(resolveUsesColorfulPreferenceIcons(AppIconStyle.AUTO, settingsScope = true))
        assertFalse(resolveUsesColorfulPreferenceIcons(AppIconStyle.AUTO, settingsScope = false))
    }
}
