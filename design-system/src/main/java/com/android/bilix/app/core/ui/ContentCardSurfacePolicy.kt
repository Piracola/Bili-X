package com.android.bilix.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared content-card decisions for feed / search / dynamic list shells. */
data class ContentCardSurfaceSpec(
    val usesTonalContainerTreatment: Boolean,
    val cornerLevel: ContainerLevel,
    val borderWidthDp: Float,
    val borderAlpha: Float,
    val tonalElevationDp: Float,
    val shadowElevationDp: Float
)

/** 内容卡片唯一的表面规格：统一走色调容器 + 细描边。 */
val AppContentCardSurface = ContentCardSurfaceSpec(
    usesTonalContainerTreatment = true,
    cornerLevel = ContainerLevel.Card,
    borderWidthDp = 0.8f,
    borderAlpha = 0.22f,
    tonalElevationDp = 0f,
    shadowElevationDp = 0f
)

@Composable
fun contentCardSurfaceSpec(): ContentCardSurfaceSpec = AppContentCardSurface

fun resolveContentCardCornerDp(
    liquidGlassEnabled: Boolean = true,
): Dp = AppShapes.resolveContainerCornerDp(
    level = ContainerLevel.Card,
    liquidGlassEnabled = liquidGlassEnabled
)
