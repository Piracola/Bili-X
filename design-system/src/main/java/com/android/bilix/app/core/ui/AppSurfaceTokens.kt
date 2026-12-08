package com.android.bilix.app.core.ui
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 两值主题的表面 tokens。用这些访问器替代 feature 页面对
 * `MaterialTheme.colorScheme.surface` / `.background` 的直接读取，
 * 让 AMOLED、动态取色与 Miuix 桥接在两种主题风格下保持一致。
 *
 * - 卡片容器 = surfaceContainer（Miuix 桥接映射到同名上游语义角色）。
 * - 页面 / 分组列表 / chrome 背景 = 桥接后的 Material background。
 *   Miuix 的原生 background 是另一种表面，不能作为页面画布使用。
 */
object AppSurfaceTokens {

    /** Standard outline width for bordered cards, fields, and dialogs. */
    val OutlineWidth = 1.dp

    /** Standard frosted glass surface scrim opacity to prevent scrolling content bleed-through. */
    const val FrostedScrimAlpha = 0.65f
    fun resolveCardContainer(colorScheme: ColorScheme): Color = colorScheme.surfaceContainer

    /** 视频卡片保留主题容器色；玻璃的透明度与采样由卡片材质层独立处理。 */
    fun resolveVideoCardContainer(
        colorScheme: ColorScheme,
        @Suppress("UNUSED_PARAMETER") glassEnabled: Boolean,
    ): Color = resolveCardContainer(colorScheme)

    @Composable
    @ReadOnlyComposable
    fun videoCardContainer(glassEnabled: Boolean = false): Color =
        resolveVideoCardContainer(MaterialTheme.colorScheme, glassEnabled)
    fun resolveBackground(colorScheme: ColorScheme): Color = colorScheme.background
    fun resolveGroupedListContainer(colorScheme: ColorScheme): Color = resolveBackground(colorScheme)
    fun resolveChromeBackground(colorScheme: ColorScheme): Color = resolveBackground(colorScheme)
    fun resolveDivider(colorScheme: ColorScheme): Color = colorScheme.outlineVariant
    fun resolveSearchContainer(colorScheme: ColorScheme): Color = colorScheme.surfaceContainerHigh
    fun resolveSearchContent(colorScheme: ColorScheme): Color = colorScheme.onSurfaceVariant

    @Composable
    @ReadOnlyComposable
    fun cardContainer(): Color = resolveCardContainer(MaterialTheme.colorScheme)

    @Composable
    @ReadOnlyComposable
    fun groupedListContainer(): Color = resolveGroupedListContainer(MaterialTheme.colorScheme)

    @Composable
    @ReadOnlyComposable
    fun chromeBackground(): Color = resolveChromeBackground(MaterialTheme.colorScheme)

    @Composable
    @ReadOnlyComposable
    fun divider(): Color = resolveDivider(MaterialTheme.colorScheme)

    @Composable
    @ReadOnlyComposable
    fun searchContainer(): Color = MiuixTheme.colorScheme.surfaceContainerHigh

    @Composable
    @ReadOnlyComposable
    fun searchContent(): Color = MiuixTheme.colorScheme.onSurfaceContainerHigh

    @Composable
    @ReadOnlyComposable
    fun onSurfaceVariantSummary(): Color = MiuixTheme.colorScheme.onSurfaceVariantSummary

    @Composable
    @ReadOnlyComposable
    fun onSurfaceVariantActions(): Color = MiuixTheme.colorScheme.onSurfaceVariantActions

    @Composable
    @ReadOnlyComposable
    fun secondaryContainer(): Color = MiuixTheme.colorScheme.secondaryContainer

    @Composable
    @ReadOnlyComposable
    fun onSecondaryContainer(): Color = MiuixTheme.colorScheme.onSecondaryContainer

    @Composable
    @ReadOnlyComposable
    // 页面基础色不随玻璃开关分流：MD3 保留生成色板，Miuix 使用桥接后的原生 surface。
    // 卡片、搜索框与原生组件仍分别读取各自的容器角色。
    fun background(): Color = resolveBackground(MaterialTheme.colorScheme)

    @Composable
    @ReadOnlyComposable
    fun surface(): Color = MiuixTheme.colorScheme.surface

    @Composable
    @ReadOnlyComposable
    fun surfaceContainer(): Color = MiuixTheme.colorScheme.surfaceContainer

    @Composable
    @ReadOnlyComposable
    fun surfaceContainerHigh(): Color = MiuixTheme.colorScheme.surfaceContainerHigh

    @Composable
    @ReadOnlyComposable
    fun surfaceContainerHighest(): Color = MiuixTheme.colorScheme.surfaceContainerHighest

    @Composable
    @ReadOnlyComposable
    fun onSurface(): Color = MiuixTheme.colorScheme.onSurface

    @Composable
    @ReadOnlyComposable
    fun onSurfaceSecondary(): Color = MiuixTheme.colorScheme.onSurfaceSecondary

    @Composable
    @ReadOnlyComposable
    fun onSurfaceContainer(): Color = MiuixTheme.colorScheme.onSurfaceContainer

    @Composable
    @ReadOnlyComposable
    fun onSurfaceContainerHigh(): Color = MiuixTheme.colorScheme.onSurfaceContainerHigh

    @Composable
    @ReadOnlyComposable
    fun onSurfaceContainerHighest(): Color = MiuixTheme.colorScheme.onSurfaceContainerHighest

    @Composable
    @ReadOnlyComposable
    fun primary(): Color = MiuixTheme.colorScheme.primary

    /** 原生 Miuix 统一先合成到页面底色，避免同一选中态随 dock、列表底面变色。 */
    fun resolveSelectionContainer(
        accent: Color,
        pageSurface: Color,
        liquidGlassEnabled: Boolean,
    ): Color {
        val tint = accent.copy(alpha = 0.14f)
        return if (isMiuixNonGlassEnabled(liquidGlassEnabled)) {
            tint.compositeOver(pageSurface.copy(alpha = 1f))
        } else tint
    }

    /** 玻璃保留原有透明度；关闭玻璃后原生 Miuix 的导航、分类共用不透明选中底色。 */
    @Composable
    @ReadOnlyComposable
    fun selectionContainer(): Color = resolveSelectionContainer(
        accent = primary(),
        pageSurface = background(),
        liquidGlassEnabled = LocalAppThemeConfig.current.liquidGlassEnabled,
    )

    @Composable
    @ReadOnlyComposable
    fun primaryContainer(): Color = MiuixTheme.colorScheme.primaryContainer

    @Composable
    @ReadOnlyComposable
    fun onPrimaryContainer(): Color = MiuixTheme.colorScheme.onPrimaryContainer

    @Composable
    @ReadOnlyComposable
    fun outline(): Color = MiuixTheme.colorScheme.outline

    @Composable
    @ReadOnlyComposable
    fun error(): Color = MiuixTheme.colorScheme.error

    @Composable
    @ReadOnlyComposable
    fun disabledContent(): Color = MiuixTheme.colorScheme.disabledOnSurface
}