package com.android.bilix.app.core.ui.components

import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals

class AppPreferenceTypographyTest {

    @Test
    fun `preference item title weight floors at semibold`() {
        // 主题没给字重、或字重低于 SemiBold 时，设置项标题统一抬到 SemiBold，避免同页标题粗细不一。
        assertEquals(FontWeight.SemiBold, resolveAppPreferenceItemTitleWeight(null))
        assertEquals(FontWeight.SemiBold, resolveAppPreferenceItemTitleWeight(FontWeight.Light))
        assertEquals(FontWeight.SemiBold, resolveAppPreferenceItemTitleWeight(FontWeight.Normal))
        assertEquals(FontWeight.SemiBold, resolveAppPreferenceItemTitleWeight(FontWeight.Medium))
        assertEquals(FontWeight.SemiBold, resolveAppPreferenceItemTitleWeight(FontWeight.SemiBold))
    }

    @Test
    fun `preference item title weight preserves bolder theme weights`() {
        // 用户全局字重档位调得更粗时保留其选择，只保证不比 SemiBold 更细。
        assertEquals(FontWeight.Bold, resolveAppPreferenceItemTitleWeight(FontWeight.Bold))
        assertEquals(FontWeight.ExtraBold, resolveAppPreferenceItemTitleWeight(FontWeight.ExtraBold))
        assertEquals(FontWeight.Black, resolveAppPreferenceItemTitleWeight(FontWeight.Black))
    }
}
