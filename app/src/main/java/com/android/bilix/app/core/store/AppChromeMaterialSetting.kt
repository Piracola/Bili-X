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
    /** 机型是否支持原生液态玻璃；不支持时落到磨砂档，避免硬跑玻璃材质。 */
    liquidGlassSupported: Boolean = true,
): AppChromeMaterialSetting {
    val material = when {
        storedValue != null -> AppChromeMaterialSetting.fromValue(storedValue)
        legacyLiquidGlassEnabled -> AppChromeMaterialSetting.LIQUID_GLASS
        legacyHeaderBlurEnabled || legacyBottomBarBlurEnabled -> AppChromeMaterialSetting.BLUR
        else -> AppChromeMaterialSetting.SOLID
    }
    return if (material == AppChromeMaterialSetting.LIQUID_GLASS && !liquidGlassSupported) {
        AppChromeMaterialSetting.BLUR
    } else {
        material
    }
}
