package com.android.bilix.app.core.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class UiPresetPolicyTest {

    @Test
    fun unknownPresetValue_fallsBackToMd3() {
        assertEquals(UiPreset.MD3, UiPreset.fromValue(99))
    }

    @Test
    fun unknownVariantValue_fallsBackToMiuix() {
        assertEquals(AndroidNativeVariant.MIUIX, AndroidNativeVariant.fromValue(99))
    }

    @Test
    fun removedVariantValue_followsPlainFallback() {
        // 历史值 2 的 MATERIAL3 特例已随主题选择入口撤掉，不再为其保留映射。
        assertEquals(AndroidNativeVariant.MIUIX, AndroidNativeVariant.fromValue(2))
    }

    @Test
    fun runtimeStyleEnum_keepsOnlyTwoValues() {
        assertEquals(setOf(AppUiStyle.MATERIAL3, AppUiStyle.MIUIX), AppUiStyle.entries.toSet())
    }

    @Test
    fun persistedValues_roundTripThroughFromValue() {
        UiPreset.entries.forEach { assertEquals(it, UiPreset.fromValue(it.value)) }
        AndroidNativeVariant.entries.forEach { assertEquals(it, AndroidNativeVariant.fromValue(it.value)) }
    }
}
