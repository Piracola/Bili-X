package com.android.bilix.app.core.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 列表条目呈现样式(用户可切换)。
 * - [AUTO]:系统原生条目(默认)。枚举名沿用持久化值 `AUTO`，不再有折叠语义。
 * - [CUSTOM]:项目自定义条目。列表条目渲染目前不读该值,两档可见差异只在设置页单选值的字号。
 */
enum class AppListItemStyle {
    AUTO,
    CUSTOM,
}

/**
 * 从持久化字符串解析 [AppListItemStyle]。
 *
 * 旧版本的「原生组件」档写入的就是 `NATIVE`，该档已删除；它与缺失、非法值一样回退
 * [AppListItemStyle.AUTO],因此存量偏好落到「默认」,不会卡在已删选项。
 */
fun resolveAppListItemStylePreference(rawValue: String?): AppListItemStyle =
    if (rawValue == AppListItemStyle.CUSTOM.name) AppListItemStyle.CUSTOM
    else AppListItemStyle.AUTO

/** 全局列表条目样式 CompositionLocal,主题层提供用户显式选择。 */
val LocalAppListItemStyle = staticCompositionLocalOf {
    AppListItemStyle.AUTO
}
