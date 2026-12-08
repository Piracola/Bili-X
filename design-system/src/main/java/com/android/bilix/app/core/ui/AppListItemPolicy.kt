package com.android.bilix.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 列表条目呈现样式(用户可切换)。
 * - [AUTO] / [NATIVE]:系统原生条目（AUTO 与 NATIVE 等价）。
 * - [CUSTOM]:项目自定义条目(圆角图标容器 + 自定义 Row)。
 */
enum class AppListItemStyle {
    AUTO,
    CUSTOM,
    NATIVE,
}

fun resolveAppListItemStyle(style: AppListItemStyle): AppListItemStyle = when (style) {
    AppListItemStyle.AUTO -> AppListItemStyle.NATIVE
    AppListItemStyle.CUSTOM -> AppListItemStyle.CUSTOM
    AppListItemStyle.NATIVE -> AppListItemStyle.NATIVE
}

/** 从持久化字符串解析 [AppListItemStyle],非法或缺失值回退 [AppListItemStyle.AUTO]。 */
fun resolveAppListItemStylePreference(rawValue: String?): AppListItemStyle {
    return runCatching {
        rawValue?.let(AppListItemStyle::valueOf)
    }.getOrNull() ?: AppListItemStyle.AUTO
}

/** 全局列表条目样式 CompositionLocal,主题层提供用户显式选择。 */
val LocalAppListItemStyle = staticCompositionLocalOf {
    AppListItemStyle.AUTO
}

/** 解析当前生效的列表条目样式(处理 AUTO 折叠)。 */
@Composable
fun rememberResolvedAppListItemStyle(): AppListItemStyle =
    resolveAppListItemStyle(LocalAppListItemStyle.current)
