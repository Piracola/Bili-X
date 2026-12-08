package com.android.bilix.app.feature.settings

import androidx.compose.ui.graphics.Color
import com.android.bilix.app.core.ui.AppEntryIconPalette

/**
 * 设置页同级条目的多彩色板，与偏好分组内的入口彩色分配共用同一份定义。
 */
internal val SettingsSiblingIconPalette: List<Color> = AppEntryIconPalette

/**
 * @param colorful 传 true 取七彩入口色，false 请求中性色。
 */
internal fun resolveSettingsSiblingIconTint(
    siblingIndex: Int,
    paletteOffset: Int = 0,
    colorful: Boolean = false,
): Color {
    if (!colorful) return Color.Unspecified
    val paletteIndex = Math.floorMod(siblingIndex + paletteOffset, SettingsSiblingIconPalette.size)
    return SettingsSiblingIconPalette[paletteIndex]
}

internal fun resolveSettingsSiblingIconTints(
    siblingCount: Int,
    paletteOffset: Int = 0,
    colorful: Boolean = false,
): List<Color> {
    require(siblingCount >= 0) { "Sibling count must not be negative" }
    return List(siblingCount) { index ->
        resolveSettingsSiblingIconTint(index, paletteOffset, colorful)
    }
}

/** 按当前界面风格解析同级图标色：统一使用七彩入口色。 */
internal fun rememberSettingsSiblingIconTints(
    siblingCount: Int,
    paletteOffset: Int = 0,
): List<Color> = resolveSettingsSiblingIconTints(
    siblingCount = siblingCount,
    paletteOffset = paletteOffset,
    colorful = true,
)
