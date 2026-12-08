package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class AppListItemPolicyTest {

    // 折叠后 AUTO 只剩一条折叠路径，不再区分运行时主题。
    @Test
    fun `auto style resolves to native item`() {
        assertEquals(
            AppListItemStyle.NATIVE,
            resolveAppListItemStyle(AppListItemStyle.AUTO),
        )
    }

    @Test
    fun `explicit style is preserved`() {
        assertEquals(
            AppListItemStyle.NATIVE,
            resolveAppListItemStyle(AppListItemStyle.NATIVE),
        )
        assertEquals(
            AppListItemStyle.CUSTOM,
            resolveAppListItemStyle(AppListItemStyle.CUSTOM),
        )
    }

    @Test
    fun `preference parsing falls back to auto`() {
        assertEquals(AppListItemStyle.CUSTOM, resolveAppListItemStylePreference("CUSTOM"))
        assertEquals(AppListItemStyle.NATIVE, resolveAppListItemStylePreference("NATIVE"))
        assertEquals(AppListItemStyle.AUTO, resolveAppListItemStylePreference(null))
        assertEquals(AppListItemStyle.AUTO, resolveAppListItemStylePreference("UNKNOWN_VALUE"))
    }
}
