package com.android.bilix.app.feature.home.components

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSelectionIndicatorPolicyTest {

    @Test
    fun `non glass keeps capsule`() {
        assertEquals(
            HomeSelectionIndicatorStyle.CAPSULE,
            resolveHomeSelectionIndicatorStyle(
                liquidGlassEnabled = false,
            ),
        )
    }

    @Test
    fun `liquid glass uses capsule`() {
        assertEquals(
            HomeSelectionIndicatorStyle.CAPSULE,
            resolveHomeSelectionIndicatorStyle(
                liquidGlassEnabled = true,
            ),
        )
    }

    @Test
    fun `liquid glass takes priority over forced material underline`() {
        assertEquals(
            HomeSelectionIndicatorStyle.CAPSULE,
            resolveHomeSelectionIndicatorStyle(
                liquidGlassEnabled = true,
                forceMaterialUnderline = true,
            ),
        )
    }

    @Test
    fun `legacy home tabs force underline`() {
        assertEquals(
            HomeSelectionIndicatorStyle.MD3_UNDERLINE,
            resolveHomeSelectionIndicatorStyle(
                liquidGlassEnabled = false,
                forceMaterialUnderline = true,
            ),
        )
    }
}
