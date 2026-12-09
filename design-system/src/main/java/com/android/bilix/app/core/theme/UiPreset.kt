package com.android.bilix.app.core.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiPreset(val value: Int, val label: String) {
    IOS(0, "iOS"),
    MD3(1, "安卓原生");

    companion object {
        fun fromValue(value: Int): UiPreset = fromValueOrNull(value) ?: MD3

        fun fromValueOrNull(value: Int): UiPreset? = entries.find { it.value == value }
    }
}

enum class AndroidNativeVariant(val value: Int, val label: String) {
    MATERIAL3(0, "Material 3"),
    MIUIX(1, "Miuix");

    companion object {
        fun fromValue(value: Int): AndroidNativeVariant = fromValueOrNull(value) ?: MIUIX

        fun fromValueOrNull(value: Int): AndroidNativeVariant? = entries.find { it.value == value }
    }
}

/**
 * 运行时主题（两值）：MIUIX / MATERIAL3。
 * 主题选择入口已撤掉，设置层把运行时取值固定为 MIUIX；MATERIAL3 只剩播放器通用菜单等显式分支。
 */
enum class AppUiStyle {
    MATERIAL3,
    MIUIX,
}

/** 两值运行时主题 Local。 */
val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.MIUIX }
val LocalDynamicColorActive = staticCompositionLocalOf { false }
val LocalSettingsLiquidGlassEnabled = staticCompositionLocalOf { false }
