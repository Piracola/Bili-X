package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class AppListItemPolicyTest {

    @Test
    fun `only auto and custom remain`() {
        assertEquals(listOf(AppListItemStyle.AUTO, AppListItemStyle.CUSTOM), AppListItemStyle.entries)
    }

    @Test
    fun `preference parsing keeps custom and falls back to auto`() {
        assertEquals(AppListItemStyle.CUSTOM, resolveAppListItemStylePreference("CUSTOM"))
        assertEquals(AppListItemStyle.AUTO, resolveAppListItemStylePreference("AUTO"))
        assertEquals(AppListItemStyle.AUTO, resolveAppListItemStylePreference(null))
        assertEquals(AppListItemStyle.AUTO, resolveAppListItemStylePreference("UNKNOWN_VALUE"))
    }

    @Test
    fun `legacy native preference falls back to auto`() {
        // 旧版本「原生组件」档已删除,存量偏好不能卡在已删选项上。
        assertEquals(AppListItemStyle.AUTO, resolveAppListItemStylePreference("NATIVE"))
    }
}
