package com.android.bilix.app.feature.home.components

internal enum class HomeSelectionIndicatorStyle {
    CAPSULE,
    MD3_UNDERLINE,
}

internal fun resolveHomeSelectionIndicatorStyle(
    liquidGlassEnabled: Boolean,
    forceMaterialUnderline: Boolean = false,
): HomeSelectionIndicatorStyle = when {
    // 2026-12-10：首页分栏选中态统一为纯色横条。
    // forceMaterialUnderline 的优先级高于液态玻璃：玻璃档不再退回滑动胶囊。
    forceMaterialUnderline -> HomeSelectionIndicatorStyle.MD3_UNDERLINE
    liquidGlassEnabled -> HomeSelectionIndicatorStyle.CAPSULE
    else -> HomeSelectionIndicatorStyle.CAPSULE
}
