package com.android.bilix.app.core.ui

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/**
 * 两套渲染线：原生 Miuix 与液态玻璃。主题风格不再是渲染线，
 * 玻璃只在 Android 13+ 且开启时接管表面材质。
 */
enum class AppThemeRenderer {
    /** Miuix 原生渲染线。 */
    MIUIX,
    /** 独立液态玻璃渲染线。 */
    LIQUID_GLASS,
}

fun resolveAppThemeRenderer(
    liquidGlassEnabled: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT,
): AppThemeRenderer = if (
    liquidGlassEnabled && sdkInt >= Build.VERSION_CODES.TIRAMISU
) {
    AppThemeRenderer.LIQUID_GLASS
} else {
    AppThemeRenderer.MIUIX
}

@Composable
@ReadOnlyComposable
fun rememberAppThemeRenderer(): AppThemeRenderer = resolveAppThemeRenderer(
    liquidGlassEnabled = LocalAppThemeConfig.current.liquidGlassEnabled,
)
