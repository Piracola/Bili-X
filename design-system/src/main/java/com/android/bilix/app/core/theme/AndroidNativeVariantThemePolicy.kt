package com.android.bilix.app.core.theme

import com.android.bilix.app.core.ui.AppShapeTokens
import top.yukonga.miuix.kmp.theme.TextStyles

/** 全应用唯一的曲率缩放：沿用 Miuix 更圆润的基准。 */
val CornerRadiusScale: Float = AppShapeTokens.MiuixCornerRadiusScale

data class AndroidNativeChromeTokens(
    val containerCornerRadiusDp: Int,
    val pillCornerRadiusDp: Int,
    val selectedContainerAlpha: Float,
    val tonalSurfaceElevationDp: Int,
    val denseHorizontalSpacingDp: Int,
    val rowMinTouchTargetDp: Int,
    val expressiveMotionDurationMillis: Int,
    val motionScale: Float,
    val motionStandardMillis: Int,
    val motionEmphasizedMillis: Int
)

/**
 * 原生 chrome 的尺寸与动效基准。主题不再改变这些数值：圆角、留白、
 * 触控高度与动效时长只有这一份，玻璃状态只在绘制层改变表面。
 */
val AppNativeChromeTokens = AndroidNativeChromeTokens(
    containerCornerRadiusDp = 20,
    pillCornerRadiusDp = 22,
    selectedContainerAlpha = 0.18f,
    tonalSurfaceElevationDp = 0,
    denseHorizontalSpacingDp = 16,
    // Miuix controls use denser visual geometry. A 48dp visual minimum makes
    // buttons and preference rows look inflated; accessibility hit slop is
    // handled by the component instead of enlarging its visible container.
    rowMinTouchTargetDp = 44,
    expressiveMotionDurationMillis = 180,
    motionScale = 1f,
    motionStandardMillis = 180,
    motionEmphasizedMillis = 240
)

/** 原生 Miuix 组件字阶：从共享 Material 字阶桥接，切玻璃状态时字号与行高不跳变。 */
fun resolveMiuixTextStyles(): TextStyles = BiliMiuixTypography.toMiuixTextStyles()
