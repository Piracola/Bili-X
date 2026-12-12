package com.android.bilix.app.core.store

import com.android.bilix.app.core.ui.AppChromeMaterial

/**
 * 全局界面材质档位。
 *
 * 顶栏、底栏以及它们的折叠 / 展开态共用这一个选择：
 * 磨砂玻璃、液态玻璃、无特效节能三档。
 * 旧版「顶部栏磨砂」「底栏磨砂」「液态玻璃」三个开关已经并入这里，
 * 旧的覆盖关系（开玻璃就强制关磨砂）不再存在。
 */
enum class AppChromeMaterialSetting(val value: Int) {
    BLUR(0),
    LIQUID_GLASS(1),
    SOLID(2),
    ;

    /** 设计系统侧的材质枚举，运行时按同一档位渲染。 */
    val chromeMaterial: AppChromeMaterial
        get() = when (this) {
            BLUR -> AppChromeMaterial.BLUR
            LIQUID_GLASS -> AppChromeMaterial.LIQUID_GLASS
            SOLID -> AppChromeMaterial.SOLID
        }

    /** 顶栏与底栏的磨砂由同一档位驱动。 */
    val blurEnabled: Boolean
        get() = this == BLUR

    val liquidGlassEnabled: Boolean
        get() = this == LIQUID_GLASS

    /** 设置搜索里显示的档位名称。 */
    val label: String
        get() = when (this) {
            BLUR -> "磨砂玻璃"
            LIQUID_GLASS -> "液态玻璃"
            SOLID -> "无特效节能"
        }

    companion object {
        fun fromValue(value: Int?): AppChromeMaterialSetting =
            entries.firstOrNull { it.value == value } ?: SOLID
    }
}

/**
 * 旧配置迁移到统一材质档位。
 *
 * 已有全局液态玻璃选择优先尊重；否则任一旧磨砂开关开着都算磨砂档；
 * 都没有就是无特效节能。
 */
internal fun resolveAppChromeMaterialSetting(
    storedValue: Int?,
    legacyLiquidGlassEnabled: Boolean,
    legacyHeaderBlurEnabled: Boolean,
    legacyBottomBarBlurEnabled: Boolean,
): AppChromeMaterialSetting {
    if (storedValue != null) return AppChromeMaterialSetting.fromValue(storedValue)
    if (legacyLiquidGlassEnabled) return AppChromeMaterialSetting.LIQUID_GLASS
    if (legacyHeaderBlurEnabled || legacyBottomBarBlurEnabled) return AppChromeMaterialSetting.BLUR
    return AppChromeMaterialSetting.SOLID
}
