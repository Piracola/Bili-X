@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.android.bilix.app.core.ui.components

import com.android.bilix.app.core.ui.AppChromeSizeTokens
import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.LocalAppEntryIconColorCursor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.automirrored.filled.ArrowForwardIos
import com.android.bilix.app.core.ui.icons.filled.Clear
import com.android.bilix.app.core.ui.icons.filled.Search
import com.android.bilix.app.core.ui.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt
import com.android.bilix.app.core.theme.LocalDynamicColorActive
import com.android.bilix.app.core.theme.AppNativeChromeTokens
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.isMiuixNonGlassEnabled
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.ui.AppCompactCapsuleChrome
import com.android.bilix.app.core.ui.LocalAppIconStyle
import com.android.bilix.app.core.ui.LocalAppListItemStyle
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.LocalGlobalWallpaperBackdropVisible
import com.android.bilix.app.core.ui.AppIconStyle
import com.android.bilix.app.core.ui.AppListItemStyle
import com.android.bilix.app.core.ui.rememberResolvedAppIconStyle
import com.android.bilix.app.core.ui.rememberResolvedAppListItemStyle
import com.android.bilix.app.core.ui.icons.filled.*
import com.android.bilix.app.core.ui.icons.outlined.*
import com.android.bilix.app.core.ui.AppSurfaceTokens
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.ArrowPreference as MiuixArrowPreference
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SearchBarDefaults
import com.android.bilix.app.core.ui.icons.miuix.MiuixIcons
import com.android.bilix.app.core.ui.icons.miuix.basic.Search as NativeSearch
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults as MiuixTextFieldDefaults
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleSurface
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.theme.MiuixTheme


/**
 * Trailing preference value layout (version / channel / short detail on the right).
 *
 * Previously hard-capped at 120.dp + single-line ellipsis, which clipped common Chinese
 * labels like「开源约定与官方渠道」and version strings on phone-width settings rows.
 * Shared by every AdaptivePreferenceContent renderer (MD3 / Miuix / fallback).
 */
internal const val APP_PREFERENCE_VALUE_MAX_WIDTH_DP = 200
internal const val APP_PREFERENCE_VALUE_MAX_WIDTH_FRACTION = 0.42f
private val PreferenceShortValueWidth = 48.sp

/**
 * 设置页分区标题的上下内边距与字距：MD3 与 MIUI X 两条路径共用同一组取值，
 * 避免切换主题时分区之间出现节奏跳变。
 */
internal const val APP_PREFERENCE_SECTION_TITLE_TOP_PADDING_DP = 28
internal const val APP_PREFERENCE_SECTION_TITLE_BOTTOM_PADDING_DP = 10
internal val APP_PREFERENCE_SECTION_TITLE_LETTER_SPACING = 0.sp
internal const val APP_PREFERENCE_VALUE_MAX_LINES = 2

/** 行尾当前值与箭头之间的间距；三个渲染分支共用，不再出现 0dp 贴边。 */
internal const val APP_PREFERENCE_VALUE_CHEVRON_GAP_DP = 6

internal fun resolveAdaptivePreferenceValueMaxWidthPx(
    availableWidthPx: Int,
    defaultMaxWidthPx: Int,
    shortValueWidthPx: Int,
): Int {
    val proportionalMaxPx = (availableWidthPx * APP_PREFERENCE_VALUE_MAX_WIDTH_FRACTION).roundToInt()
    // 给百分比、数量等短值保留一行空间，长值按比例限制。
    return minOf(availableWidthPx, defaultMaxWidthPx, maxOf(shortValueWidthPx, proportionalMaxPx))
}

internal fun Modifier.appPreferenceValueTextModifier(): Modifier = layout { measurable, constraints ->
    val cappedMaxWidth = if (constraints.hasBoundedWidth) {
        resolveAdaptivePreferenceValueMaxWidthPx(
            availableWidthPx = constraints.maxWidth,
            defaultMaxWidthPx = APP_PREFERENCE_VALUE_MAX_WIDTH_DP.dp.roundToPx(),
            shortValueWidthPx = PreferenceShortValueWidth.roundToPx(),
        )
    } else {
        APP_PREFERENCE_VALUE_MAX_WIDTH_DP.dp.roundToPx()
    }
    val adjustedConstraints = constraints.copy(
        minWidth = constraints.minWidth.coerceAtMost(cappedMaxWidth),
        maxWidth = cappedMaxWidth,
    )
    val placeable = measurable.measure(adjustedConstraints)
    layout(placeable.width, placeable.height) {
        placeable.placeRelative(0, 0)
    }
}

//  Common iOS List Components (Reused across Settings, Profile, etc.)

data class AdaptiveListComponentVisualSpec(
    val sectionStartPaddingDp: Int,
    val groupCornerRadiusDp: Int,
    val groupTonalElevationDp: Int,
    val iconCornerRadiusDp: Int,
    val iconContainerSizeDp: Int,
    val iconGlyphSizeDp: Int,
    val iconBackgroundAlpha: Float,
    val gridCornerRadiusDp: Int,
    val searchBarCornerRadiusDp: Int,
    val searchBarHeightDp: Int,
    val dividerThicknessDp: Float,
    val dividerStartIndentDp: Int
)

enum class AppPreferenceIconTreatment {
    TONAL,
    FILLED,
}

val LocalAppPreferenceIconTreatment = staticCompositionLocalOf {
    AppPreferenceIconTreatment.TONAL
}

/** Miuix 设置分组在全局壁纸上仍保有独立的圆角衬底。 */
val LocalMiuixPreferenceWallpaperGroups = staticCompositionLocalOf { false }

val LocalAppPreferenceGroupPresentation = staticCompositionLocalOf {
    AppPreferenceGroupPresentation.CARD
}

data class AdaptiveListRowVisualSpec(
    val insideHorizontalPaddingDp: Int,
    val insideVerticalPaddingDp: Int,
    val trailingIconSizeDp: Int,
    val trailingSpacingDp: Int,
    val minTouchTargetHeightDp: Int
)

/**
 * Semantic list capabilities consumed by feature screens without exposing the active UI style.
 */
data class AdaptiveListVisualCapabilities(
    val componentSpec: AdaptiveListComponentVisualSpec,
    val rowSpec: AdaptiveListRowVisualSpec,
    val showExplicitActionChevron: Boolean,
)

/** 行内容相对卡片内容起点的水平内边距；图标与分组标题的对齐都以此为准。 */
private const val ROW_INSIDE_HORIZONTAL_PADDING_DP = 16

internal fun resolveAdaptiveListComponentVisualSpec(): AdaptiveListComponentVisualSpec {
    val chromeTokens = AppNativeChromeTokens
    val compactChrome = AppCompactCapsuleChrome
    return AdaptiveListComponentVisualSpec(
        // 分组标题要对齐下方设置项图标的左边缘，而不是卡片背景的内边距边缘：
        // 图标位于「卡片外边距 + 行内容内边距」处，标题必须复现同一个缩进。
        sectionStartPaddingDp = APP_PREFERENCE_GROUP_HORIZONTAL_MARGIN_DP + ROW_INSIDE_HORIZONTAL_PADDING_DP,
        groupCornerRadiusDp = 16,
        groupTonalElevationDp = chromeTokens.tonalSurfaceElevationDp,
        iconCornerRadiusDp = 10,
        iconContainerSizeDp = 38,
        iconGlyphSizeDp = 20,
        iconBackgroundAlpha = chromeTokens.selectedContainerAlpha,
        gridCornerRadiusDp = 16,
        searchBarCornerRadiusDp = compactChrome.primaryCornerRadiusDp,
        searchBarHeightDp = compactChrome.primaryHeightDp,
        dividerThicknessDp = 0f,
        dividerStartIndentDp = chromeTokens.denseHorizontalSpacingDp
    )
}

@Composable
private fun rememberAdaptiveListComponentVisualSpec(): AdaptiveListComponentVisualSpec {
    val colorful = useColorfulPreferenceIcons()
    return remember(colorful) {
        val native = resolveAdaptiveListComponentVisualSpec()
        if (colorful) native.copy(iconContainerSizeDp = 32, iconGlyphSizeDp = 22, iconCornerRadiusDp = 10)
        else native
    }
}

@Composable
private fun rememberAdaptiveListRowVisualSpec(): AdaptiveListRowVisualSpec =
    resolveAdaptiveListRowVisualSpec()

internal fun resolveAdaptiveListRowVisualSpec(): AdaptiveListRowVisualSpec {
    // Miuix rows use native internal spacing.
    // Native renderers retain their intrinsic content height; long text can grow the row.
    return AdaptiveListRowVisualSpec(
        insideHorizontalPaddingDp = ROW_INSIDE_HORIZONTAL_PADDING_DP,
        insideVerticalPaddingDp = 16,
        trailingIconSizeDp = 14,
        trailingSpacingDp = AppChromeSizeTokens.MiuixPreferenceActionGapDp,
        minTouchTargetHeightDp = AppChromeSizeTokens.MiuixPreferenceRowMinHeightDp
    )
}

internal fun resolveAdaptiveListVisualCapabilities(): AdaptiveListVisualCapabilities = AdaptiveListVisualCapabilities(
    componentSpec = resolveAdaptiveListComponentVisualSpec(),
    rowSpec = resolveAdaptiveListRowVisualSpec(),
    showExplicitActionChevron = false,
)

@Composable
fun rememberAdaptiveListVisualCapabilities(): AdaptiveListVisualCapabilities {
    val componentSpec = rememberAdaptiveListComponentVisualSpec()
    return remember(componentSpec) {
        resolveAdaptiveListVisualCapabilities().copy(componentSpec = componentSpec)
    }
}

internal fun resolveAdaptiveGroupContainerColor(
    colorScheme: ColorScheme,
    globalWallpaperVisible: Boolean = false
): Color {
    val resolvedColor = colorScheme.surfaceContainer
    if (globalWallpaperVisible) {
        return com.android.bilix.app.core.ui.resolveGlobalWallpaperProtectiveColor(
            baseColor = resolvedColor,
            lightAlpha = 0.84f,
            darkAlpha = 0.88f,
        )
    }
    return resolveGlobalWallpaperListContainerColor(
        containerColor = resolvedColor,
        colorScheme = colorScheme,
        globalWallpaperVisible = globalWallpaperVisible,
        targetAlpha = 0.62f
    )
}

/** 与实际分组共用底色及壁纸透明度，供条目容器转场使用，不改变原生材质参数。 */
@Composable
fun adaptivePreferenceGroupContainerColor(): Color = resolveAdaptiveGroupContainerColor(
    colorScheme = MaterialTheme.colorScheme,
    globalWallpaperVisible = LocalGlobalWallpaperBackdropVisible.current &&
        LocalMiuixPreferenceWallpaperGroups.current,
)

internal fun resolveAdaptiveSearchBarContainerColor(
    colorScheme: ColorScheme,
    globalWallpaperVisible: Boolean = false
): Color {
    val resolvedColor = colorScheme.surfaceContainerHigh
    return resolveGlobalWallpaperListContainerColor(
        containerColor = resolvedColor,
        colorScheme = colorScheme,
        globalWallpaperVisible = globalWallpaperVisible,
        targetAlpha = 0.48f
    )
}

internal fun resolveAdaptiveSearchBarContainerOverride(
    requestedColor: Color,
    defaultColor: Color,
): Color = if (requestedColor == Color.Unspecified) defaultColor else requestedColor

internal fun shouldUseNativeMiuixSearchBar(): Boolean = true

internal fun resolveGlobalWallpaperListContainerColor(
    containerColor: Color,
    colorScheme: ColorScheme,
    globalWallpaperVisible: Boolean,
    targetAlpha: Float
): Color {
    if (!globalWallpaperVisible || containerColor.alpha == 0f) return containerColor
    if (!isDefaultListContainerColor(containerColor, colorScheme)) return containerColor
    val adjustedAlpha = if (colorScheme.background.luminance() > 0.5f) {
        targetAlpha
    } else {
        (targetAlpha + 0.12f).coerceAtMost(0.78f)
    }
    return containerColor.copy(alpha = containerColor.alpha.coerceAtMost(adjustedAlpha))
}

private fun isDefaultListContainerColor(
    color: Color,
    colorScheme: ColorScheme
): Boolean {
    val opaqueColor = color.copy(alpha = 1f)
    return opaqueColor == colorScheme.background.copy(alpha = 1f) ||
        opaqueColor == colorScheme.surface.copy(alpha = 1f) ||
        opaqueColor == colorScheme.surfaceVariant.copy(alpha = 1f) ||
        opaqueColor == colorScheme.surfaceContainer.copy(alpha = 1f) ||
        opaqueColor == colorScheme.surfaceContainerLow.copy(alpha = 1f) ||
        opaqueColor == colorScheme.surfaceContainerHigh.copy(alpha = 1f)
}

@Suppress("UNUSED_PARAMETER")
internal fun resolveAdaptiveSemanticIconTint(
    iconTint: Color,
    colorScheme: ColorScheme,
    useSemanticAccentRoles: Boolean = true,
): Color = iconTint

@Suppress("UNUSED_PARAMETER")
internal fun resolveAdaptivePreferenceIconContainerColor(
    iconTint: Color,
    semanticTint: Color,
    treatment: AppPreferenceIconTreatment,
    iconStyle: AppIconStyle = AppIconStyle.AUTO,
    colorScheme: ColorScheme? = null,
): Color = when (iconStyle) {
    AppIconStyle.THEME_CONTAINER -> colorScheme?.primaryContainer ?: semanticTint
    AppIconStyle.MD3_STANDARD -> Color.Transparent
    // AUTO（Miuix 默认）沿用调用方传入的入口色作为图标底色；MD3 走上面的 MD3_STANDARD 分支
    AppIconStyle.AUTO, AppIconStyle.SOFT_COLORFUL, AppIconStyle.VIVID_COLORFUL -> semanticTint
}

internal fun resolveAdaptivePreferenceIconContentColor(
    containerColor: Color,
    colorScheme: ColorScheme,
    iconStyle: AppIconStyle = AppIconStyle.AUTO,
    lineIconColor: Color = Color.Unspecified,
): Color {
    if (containerColor == Color.Unspecified && iconStyle != AppIconStyle.MD3_STANDARD) return colorScheme.onSurfaceVariant
    return when (iconStyle) {
        AppIconStyle.THEME_CONTAINER -> colorScheme.onPrimaryContainer
        AppIconStyle.MD3_STANDARD -> if (lineIconColor == Color.Unspecified) colorScheme.onSurfaceVariant else lineIconColor
        AppIconStyle.AUTO, AppIconStyle.SOFT_COLORFUL, AppIconStyle.VIVID_COLORFUL -> {
            val opaqueContainer = containerColor.copy(alpha = 1f)
            when {
                containerColor.alpha == 0f -> colorScheme.onSurfaceVariant
                opaqueContainer == colorScheme.surfaceContainerHigh.copy(alpha = 1f) -> colorScheme.onSurface
                else -> when (opaqueContainer) {
                    colorScheme.primary.copy(alpha = 1f) -> if (opaqueContainer.luminance() >= 0.72f) Color.Black else Color.White
                    colorScheme.secondary.copy(alpha = 1f) -> if (opaqueContainer.luminance() >= 0.72f) Color.Black else Color.White
                    colorScheme.tertiary.copy(alpha = 1f) -> if (opaqueContainer.luminance() >= 0.72f) Color.Black else Color.White
                    colorScheme.error.copy(alpha = 1f) -> if (opaqueContainer.luminance() >= 0.72f) Color.Black else Color.White
                    colorScheme.primaryContainer.copy(alpha = 1f) -> colorScheme.onPrimaryContainer
                    colorScheme.secondaryContainer.copy(alpha = 1f) -> colorScheme.onSecondaryContainer
                    colorScheme.tertiaryContainer.copy(alpha = 1f) -> colorScheme.onTertiaryContainer
                    colorScheme.errorContainer.copy(alpha = 1f) -> colorScheme.onErrorContainer
                    else -> if (opaqueContainer.luminance() >= 0.72f) Color.Black else Color.White
                }
            }
        }
    }
}

internal fun resolveAdaptivePreferenceIconGlyphColor(
    treatment: AppPreferenceIconTreatment,
    iconStyle: AppIconStyle,
    containerContentColor: Color,
    semanticIconColor: Color,
): Color = if (
    treatment == AppPreferenceIconTreatment.FILLED ||
    iconStyle == AppIconStyle.THEME_CONTAINER ||
    iconStyle == AppIconStyle.MD3_STANDARD
) {
    // MD3_STANDARD 的容器色是 Color.Transparent，若走 semanticIconColor 会得到透明
    // glyph（图标消失只剩文字）；这里用 containerContentColor（onSurfaceVariant 单色）。
    containerContentColor
} else {
    semanticIconColor
}

internal fun resolveAdaptivePreferenceIconBackgroundAlpha(
    treatment: AppPreferenceIconTreatment,
    tonalAlpha: Float,
    iconStyle: AppIconStyle = AppIconStyle.AUTO,
): Float = when (iconStyle) {
    AppIconStyle.THEME_CONTAINER -> 1f
    AppIconStyle.MD3_STANDARD -> 0f
    AppIconStyle.AUTO, AppIconStyle.SOFT_COLORFUL, AppIconStyle.VIVID_COLORFUL -> if (treatment == AppPreferenceIconTreatment.FILLED) 1f else tonalAlpha
}

@Composable
fun rememberAdaptiveSemanticIconTint(
    iconTint: Color,
    dynamicColorActive: Boolean = LocalDynamicColorActive.current
): Color {
    val colorScheme = MaterialTheme.colorScheme
    val cursor = LocalAppEntryIconColorCursor.current
    val neutralEntryColor = AppContentColors.secondaryText()
    val requestsNeutralEntryColor = iconTint == Color.Unspecified || iconTint == neutralEntryColor
    // Miuix 分组内的中性图标请求按声明顺序取多彩入口色；其余情况保持语义解析结果
    if (cursor != null && requestsNeutralEntryColor) {
        return remember(cursor) { cursor.nextColor() }
    }
    return remember(iconTint, dynamicColorActive, colorScheme) {
        resolveAdaptiveSemanticIconTint(
            iconTint = iconTint,
            colorScheme = colorScheme,
            useSemanticAccentRoles = dynamicColorActive,
        )
    }
}

/**
 * 与 [AdaptivePreferenceContent] 图标最终呈现一致的颜色：MD3 官方推荐预设
 * 下为 onSurfaceVariant 单色，Miuix 默认同样使用中性色；主题容器样式显式使用主题色。
 * 用于无容器图标（如 WindowSpinnerPreference 的 startAction、发布渠道卡片），
 * 避免仅经 [rememberAdaptiveSemanticIconTint] 落到主题主色、与其他条目不一致。
 */
@Composable
fun rememberAdaptivePreferenceIconTint(
    iconTint: Color,
): Color {
    val iconStyle = rememberResolvedAppIconStyle()
    val colorScheme = MaterialTheme.colorScheme
    val lineIconColor = com.android.bilix.app.core.ui.LocalAppLineIconColor.current
    return remember(iconTint, iconStyle, colorScheme, lineIconColor) {
        when (iconStyle) {
            AppIconStyle.THEME_CONTAINER -> colorScheme.primary
            AppIconStyle.MD3_STANDARD -> if (lineIconColor == Color.Unspecified) colorScheme.onSurfaceVariant else lineIconColor
            else -> colorScheme.onSurfaceVariant
        }
    }
}

@Composable
fun rememberAdaptivePreferenceIconContentColor(
    containerColor: Color,
): Color {
    if (useColorfulPreferenceIcons()) return Color.White
    val colorScheme = MaterialTheme.colorScheme
    val iconStyle = rememberResolvedAppIconStyle()
    val lineIconColor = com.android.bilix.app.core.ui.LocalAppLineIconColor.current
    return remember(containerColor, colorScheme, iconStyle, lineIconColor) {
        resolveAdaptivePreferenceIconContentColor(containerColor, colorScheme, iconStyle, lineIconColor)
    }
}

@Composable
fun rememberAdaptivePreferenceIconContainerColor(
    iconTint: Color,
    colorKey: String? = null,
): Color {
    val treatment = LocalAppPreferenceIconTreatment.current
    val semanticTint = rememberAdaptiveSemanticIconTint(iconTint)
    if (useColorfulPreferenceIcons()) {
        return colorfulPreferenceIconColor(colorKey, semanticTint)
    }
    val iconStyle = rememberResolvedAppIconStyle()
    val colorScheme = MaterialTheme.colorScheme
    return remember(iconTint, semanticTint, treatment, iconStyle, colorScheme) {
        resolveAdaptivePreferenceIconContainerColor(
            iconTint = iconTint,
            semanticTint = semanticTint,
            treatment = treatment,
            iconStyle = iconStyle,
            colorScheme = colorScheme,
        )
    }
}

@Composable
fun AppAdaptiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) = AppSwitch(
    checked = checked,
    onCheckedChange = onCheckedChange,
    enabled = enabled,
    modifier = modifier,
)

@Composable
fun AdaptivePreferenceSectionTitleRenderer(title: String, startPaddingDp: Int? = null) {
    val visualSpec = rememberAdaptiveListComponentVisualSpec()
    // 分组标题统一走共享字阶（17sp，字重跟随主题字阶 / 全局字重档位），
    // 切换主题时字号不跳动，也不会再比设置项标题小。
    // 默认缩进 = 卡片外边距 + 行内容内边距，正好落在设置行图标的左缘；
    // 卡片不是共享分组渲染器画的、外层已经有水平内边距的页面，用 [startPaddingDp] 覆盖成本地缩进。
    Text(
        text = appSearchHighlightedText(title),
        style = appPreferenceSectionTitleStyle(),
        color = AppContentColors.secondaryText(),
        modifier = Modifier.padding(
            start = (startPaddingDp ?: visualSpec.sectionStartPaddingDp).dp,
            top = APP_PREFERENCE_SECTION_TITLE_TOP_PADDING_DP.dp,
            bottom = APP_PREFERENCE_SECTION_TITLE_BOTTOM_PADDING_DP.dp
        )
    )
}

@Composable
fun AdaptivePreferenceGroupRenderer(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shape: androidx.compose.ui.graphics.Shape? = null,
    border: androidx.compose.foundation.BorderStroke? = null,
    presentation: AppPreferenceGroupPresentation = AppPreferenceGroupPresentation.CARD,
    segment: AppPreferenceGroupSegment = AppPreferenceGroupSegment.WHOLE,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedPresentation = if (
        LocalAppPreferenceGroupPresentation.current == AppPreferenceGroupPresentation.FLAT
    ) {
        AppPreferenceGroupPresentation.FLAT
    } else {
        presentation
    }
    if (resolvedPresentation == AppPreferenceGroupPresentation.FLAT) {
        Column(modifier = modifier, content = content)
        return
    }

    val visualSpec = rememberAdaptiveListComponentVisualSpec()
    val resolvedContainerColor = adaptivePreferenceGroupContainerColor()

    if (segment != AppPreferenceGroupSegment.WHOLE) {
        // 连续的懒列表分组只在首尾裁切圆角，中间段保留原有边距和容器色。
        val radius = visualSpec.groupCornerRadiusDp.dp
        val top = if (segment == AppPreferenceGroupSegment.FIRST) radius else 0.dp
        val bottom = if (segment == AppPreferenceGroupSegment.LAST) radius else 0.dp
        val segmentSurface = if (top == 0.dp && bottom == 0.dp) {
            Modifier.background(resolvedContainerColor)
        } else {
            Modifier.squircleSurface(
                color = resolvedContainerColor,
                topStart = top,
                topEnd = top,
                bottomEnd = bottom,
                bottomStart = bottom,
            )
        }
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = APP_PREFERENCE_GROUP_HORIZONTAL_MARGIN_DP.dp)
                .then(segmentSurface),
            content = content,
        )
        return
    }

    if (com.android.bilix.app.core.ui.rememberAppThemeRenderer() == com.android.bilix.app.core.ui.AppThemeRenderer.LIQUID_GLASS) {
        val glassShape = shape ?: com.android.bilix.app.core.ui.renderer.glass.AppGlassTokens.continuousShape(
            com.android.bilix.app.core.ui.renderer.glass.AppGlassTokens.CardCornerRadius
        )
        val glassBorder = border ?: androidx.compose.foundation.BorderStroke(
            com.android.bilix.app.core.ui.renderer.glass.AppGlassTokens.SpecularBorderWidth,
            com.android.bilix.app.core.ui.renderer.glass.AppGlassTokens.cardRimColor(),
        )
        Surface(
            modifier = modifier.padding(horizontal = APP_PREFERENCE_GROUP_HORIZONTAL_MARGIN_DP.dp),
            shape = glassShape,
            color = resolvedContainerColor,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            border = glassBorder,
        ) {
            Column(content = content)
        }
        return
    }

    MiuixCard(
        modifier = modifier.padding(horizontal = APP_PREFERENCE_GROUP_HORIZONTAL_MARGIN_DP.dp),
        cornerRadius = visualSpec.groupCornerRadiusDp.dp,
        insideMargin = PaddingValues(0.dp),
        colors = MiuixCardDefaults.defaultColors(color = resolvedContainerColor)
    ) {
        content()
    }
}

@Composable
internal fun AdaptiveSwitchPreferenceContent(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    iconTint: Color = AppContentColors.secondaryText(),
    textColor: Color = AppContentColors.primaryText(),
    subtitleColor: Color = AppContentColors.secondaryText(),
    titleTrailingContent: (@Composable () -> Unit)? = null,
) {
    val visualSpec = rememberAdaptiveListComponentVisualSpec()
    val rowSpec = rememberAdaptiveListRowVisualSpec()
    val iconTreatment = LocalAppPreferenceIconTreatment.current
    val iconStyle = rememberResolvedAppIconStyle()
    val effectiveIconTint = rememberAdaptivePreferenceIconContainerColor(iconTint, colorKey = title)
    val filledIconContentColor = rememberAdaptivePreferenceIconContentColor(effectiveIconTint)
    val iconContentColor = if (useColorfulPreferenceIcons()) Color.White else resolveAdaptivePreferenceIconGlyphColor(
        treatment = iconTreatment,
        iconStyle = iconStyle,
        containerContentColor = filledIconContentColor,
        semanticIconColor = effectiveIconTint,
    )
    val iconBackgroundAlpha = if (useColorfulPreferenceIcons()) 1f else resolveAdaptivePreferenceIconBackgroundAlpha(
        iconTreatment,
        visualSpec.iconBackgroundAlpha,
        iconStyle,
    )
    val liquidActivation = if (useAppLiquidValueControls()) {
        remember { LiquidSwitchActivation() }
    } else null
    val rowCheckedChange: (Boolean) -> Unit = if (liquidActivation == null) {
        appValueChangeWithFeedback(
            scene = com.android.bilix.app.core.ui.AppHapticScene.CONTROLS,
            feedbackType = { if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff },
            onValueChange = onCheckedChange,
        )
    } else {
        { liquidActivation.activate?.invoke() }
    }
    val trailingSwitch: @Composable () -> Unit = {
        CompositionLocalProvider(LocalLiquidSwitchActivation provides liquidActivation) {
            AppAdaptiveSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                // 整行提供名称与状态；开关仍处理自己的触摸和滑动。
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
    // 偏好行共用同一份文字列，只有 AppSwitch 自己选择原生或玻璃材质。
    val rowBody: @Composable (Modifier) -> Unit = { rowModifier ->
        AppPreferenceRowBody(
            title = title,
            subtitle = subtitle,
            modifier = rowModifier,
            icon = icon,
            iconContainerSize = visualSpec.iconContainerSizeDp.dp,
            iconGlyphSize = visualSpec.iconGlyphSizeDp.dp,
            iconCornerRadius = visualSpec.iconCornerRadiusDp.dp,
            iconContainerColor = effectiveIconTint,
            iconContentColor = iconContentColor,
            iconBackgroundAlpha = iconBackgroundAlpha,
            titleColor = textColor,
            subtitleColor = subtitleColor,
            titleTrailingContent = titleTrailingContent,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowSpec.minTouchTargetHeightDp.dp)
            .alpha(if (enabled) 1f else 0.6f)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = rowCheckedChange)
            .padding(
                horizontal = rowSpec.insideHorizontalPaddingDp.dp,
                vertical = rowSpec.insideVerticalPaddingDp.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        rowBody(Modifier.weight(1f))
        Spacer(modifier = Modifier.width(rowSpec.trailingSpacingDp.dp))
        trailingSwitch()
    }
}

@Composable
fun AdaptiveSliderPreferenceRenderer(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    valueLabel: String? = null,
    iconTint: Color = AppContentColors.secondaryText(),
    textColor: Color = AppContentColors.primaryText(),
    subtitleColor: Color = AppContentColors.secondaryText(),
    valueColor: Color = AppContentColors.primaryText()
) {
    val visualSpec = rememberAdaptiveListComponentVisualSpec()
    val rowSpec = rememberAdaptiveListRowVisualSpec()
    val iconTreatment = LocalAppPreferenceIconTreatment.current
    val iconStyle = rememberResolvedAppIconStyle()
    val effectiveIconTint = rememberAdaptivePreferenceIconContainerColor(iconTint, colorKey = title)
    val filledIconContentColor = rememberAdaptivePreferenceIconContentColor(effectiveIconTint)
    val iconContentColor = if (useColorfulPreferenceIcons()) Color.White else resolveAdaptivePreferenceIconGlyphColor(
        treatment = iconTreatment,
        iconStyle = iconStyle,
        containerContentColor = filledIconContentColor,
        semanticIconColor = effectiveIconTint,
    )
    val iconBackgroundAlpha = if (useColorfulPreferenceIcons()) 1f else resolveAdaptivePreferenceIconBackgroundAlpha(
        iconTreatment,
        visualSpec.iconBackgroundAlpha,
        iconStyle,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = rowSpec.insideHorizontalPaddingDp.dp,
                vertical = rowSpec.insideVerticalPaddingDp.dp
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppPreferenceRowBody(
                title = title,
                modifier = Modifier.weight(1f),
                subtitle = subtitle,
                icon = icon,
                iconContainerSize = visualSpec.iconContainerSizeDp.dp,
                iconGlyphSize = visualSpec.iconGlyphSizeDp.dp,
                iconCornerRadius = visualSpec.iconCornerRadiusDp.dp,
                iconContainerColor = effectiveIconTint,
                iconContentColor = iconContentColor,
                iconBackgroundAlpha = iconBackgroundAlpha,
                titleColor = textColor,
                subtitleColor = subtitleColor,
            )
            if (valueLabel != null) {
                Spacer(modifier = Modifier.width(rowSpec.trailingSpacingDp.dp))
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = valueColor
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        AppSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}


@Composable
internal fun AdaptivePreferenceContent(
    icon: ImageVector? = null,
    iconPainter: androidx.compose.ui.graphics.painter.Painter? = null,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    copyValue: String? = null,
    onClick: (() -> Unit)? = null,
    iconTint: Color = AppContentColors.secondaryText(),
    textColor: Color = AppContentColors.primaryText(),
    subtitleColor: Color = AppContentColors.secondaryText(),
    valueColor: Color = AppContentColors.secondaryText(),
    chevronTint: Color = AppContentColors.secondaryText().copy(alpha = 0.72f),
    enableCopy: Boolean = false,
    onCopyRequest: ((text: String, label: String?) -> Unit)? = null,
    showChevron: Boolean = true,
    contentModifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val visualSpec = rememberAdaptiveListComponentVisualSpec()
    val rowSpec = rememberAdaptiveListRowVisualSpec()
    val iconTreatment = LocalAppPreferenceIconTreatment.current
    val iconStyle = rememberResolvedAppIconStyle()
    val effectiveIconTint = rememberAdaptivePreferenceIconContainerColor(iconTint, colorKey = title)
    val filledIconContentColor = rememberAdaptivePreferenceIconContentColor(effectiveIconTint)
    val iconContentColor = if (useColorfulPreferenceIcons()) Color.White else resolveAdaptivePreferenceIconGlyphColor(
        treatment = iconTreatment,
        iconStyle = iconStyle,
        containerContentColor = filledIconContentColor,
        semanticIconColor = effectiveIconTint,
    )
    val iconBackgroundAlpha = if (useColorfulPreferenceIcons()) 1f else resolveAdaptivePreferenceIconBackgroundAlpha(
        iconTreatment,
        visualSpec.iconBackgroundAlpha,
        iconStyle,
    )
    val feedbackClick = appActionWithFeedback { onClick?.invoke() }

    // 标题 + 说明只有这一份内容：MD3 原生列表、Miuix 原生条目与自定义行共用同一字阶与同一几何。
    val rowBody: @Composable (Modifier) -> Unit = { rowModifier ->
        AppPreferenceRowBody(
            title = title,
            subtitle = subtitle,
            modifier = rowModifier,
            leading = leadingContent,
            icon = icon,
            iconPainter = iconPainter,
            iconContainerSize = visualSpec.iconContainerSizeDp.dp,
            iconGlyphSize = visualSpec.iconGlyphSizeDp.dp,
            iconCornerRadius = visualSpec.iconCornerRadiusDp.dp,
            iconContainerColor = effectiveIconTint,
            iconContentColor = iconContentColor,
            iconBackgroundAlpha = iconBackgroundAlpha,
            titleColor = textColor,
            subtitleColor = subtitleColor,
        )
    }

    // 值区宽度按渲染分支各自给：Miuix 原生条目在整行测量里已分配 endActions 宽度，
    // 再叠一层按可用宽度比例的封顶会把长值压成两行省略号，所以那一支用固定上限。
    val valueText: @Composable (Modifier) -> Unit = { valueWidthModifier ->
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = valueColor,
                maxLines = APP_PREFERENCE_VALUE_MAX_LINES,
                softWrap = true,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = valueWidthModifier.onLongPressAction(
                    enabled = enableCopy && onCopyRequest != null,
                    onLongPress = { onCopyRequest?.invoke(copyValue ?: value, title) },
                ),
            )
        }
    }
    val valueChevronGap: @Composable () -> Unit = {
        if (!value.isNullOrBlank() && onClick != null && showChevron) {
            Spacer(modifier = Modifier.width(APP_PREFERENCE_VALUE_CHEVRON_GAP_DP.dp))
        }
    }
    val chevron: @Composable () -> Unit = {
        if (onClick != null && showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = chevronTint,
                modifier = Modifier.size(AppPreferenceChevronSize),
            )
        }
    }
    val hasTrailing = trailingContent != null || !value.isNullOrBlank() || (onClick != null && showChevron)

    // Miuix 主题下条目一律走原生条目（含「自定义条目」样式），与改动前的路由一致；
    // 原生条目自带按压反馈与行内边距，文字列仍由共享字体渲染。
    // 搜索命中行继续走自绘 Row：原生条目无法给标题画命中高亮底色，
    // 这是改动前 hasAppTextSearchMatch -> MD3_BASIC 的路由，保持不变。
    if (!hasAppTextSearchMatch(title, subtitle)) {
        val miuixClick = if (contentModifier == Modifier) onClick else null
        val miuixContentModifier = if (contentModifier != Modifier && onClick != null) {
            Modifier.clickable(onClick = onClick).then(contentModifier)
        } else contentModifier
        BasicComponent(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = rowSpec.minTouchTargetHeightDp.dp)
                .then(miuixContentModifier),
            onClick = miuixClick,
            insideMargin = PaddingValues(
                horizontal = rowSpec.insideHorizontalPaddingDp.dp,
                vertical = rowSpec.insideVerticalPaddingDp.dp
            ),
            endActions = if (hasTrailing) {
                {
                    trailingContent?.invoke()
                    valueText(Modifier.widthIn(max = APP_PREFERENCE_VALUE_MAX_WIDTH_DP.dp))
                    valueChevronGap()
                    chevron()
                }
            } else null,
        ) {
            rowBody(Modifier.fillMaxWidth())
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowSpec.minTouchTargetHeightDp.dp)
            .clickable(enabled = onClick != null, onClick = feedbackClick)
            .then(contentModifier)
            .padding(
                horizontal = rowSpec.insideHorizontalPaddingDp.dp,
                vertical = rowSpec.insideVerticalPaddingDp.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        rowBody(Modifier.weight(1f))
        if (hasTrailing) {
            Spacer(modifier = Modifier.width(rowSpec.trailingSpacingDp.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                trailingContent?.invoke()
                valueText(Modifier.appPreferenceValueTextModifier())
                valueChevronGap()
                chevron()
            }
        }
    }
}

@Composable
fun AdaptivePreferenceDividerRenderer(
    modifier: Modifier = Modifier,
    startIndent: androidx.compose.ui.unit.Dp = 66.dp
) {
    // 迁移后所有样式统一使用 0.dp 分隔线，渲染器保持空操作。
    return
}


@Composable
fun AdaptivePreferenceGridItemRenderer(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    iconTint: Color = AppContentColors.secondaryText(),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = AppContentColors.primaryText(),
    modifier: Modifier = Modifier
) {
    val visualSpec = rememberAdaptiveListComponentVisualSpec()
    val iconTreatment = LocalAppPreferenceIconTreatment.current
    val iconStyle = rememberResolvedAppIconStyle()
    val effectiveIconTint = rememberAdaptivePreferenceIconContainerColor(iconTint, colorKey = title)
    val filledIconContentColor = rememberAdaptivePreferenceIconContentColor(effectiveIconTint)
    val iconContentColor = if (useColorfulPreferenceIcons()) Color.White else resolveAdaptivePreferenceIconGlyphColor(
        treatment = iconTreatment,
        iconStyle = iconStyle,
        containerContentColor = filledIconContentColor,
        semanticIconColor = effectiveIconTint,
    )
    val iconBackgroundAlpha = if (useColorfulPreferenceIcons()) 1f else resolveAdaptivePreferenceIconBackgroundAlpha(
        iconTreatment,
        visualSpec.iconBackgroundAlpha,
        iconStyle,
    )
    val itemCornerRadius = visualSpec.gridCornerRadiusDp.dp
    val resolvedContainerColor = resolveGlobalWallpaperListContainerColor(
        containerColor = containerColor,
        colorScheme = MaterialTheme.colorScheme,
        globalWallpaperVisible = LocalGlobalWallpaperBackdropVisible.current,
        targetAlpha = 0.62f
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(itemCornerRadius))
            .background(resolvedContainerColor)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (useColorfulPreferenceIcons()) 32.dp else 48.dp)
                .appPreferenceIconBackground(
                    color = effectiveIconTint.copy(alpha = iconBackgroundAlpha),
                    cornerRadius = AppShapes.containerCornerDp(ContainerLevel.Field),
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconContentColor,
                modifier = Modifier.size(if (useColorfulPreferenceIcons()) 22.dp else 26.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = appSearchHighlightedText(title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AdaptiveSearchFieldRenderer(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索",
    containerColor: Color = Color.Unspecified,
    forceExpandedInput: Boolean = false,
    onSearch: () -> Unit = {},
    onClear: () -> Unit = { onQueryChange("") },
    showClearAction: Boolean = true,
    autoFocusEnabled: Boolean = forceExpandedInput,
    focusRequester: FocusRequester? = null,
    interactionSource: MutableInteractionSource? = null,
    leadingIconHorizontalOffset: Dp = 0.dp,
) {
    // Compact geometry is shared by MD3 and Miuix. Avoid constraining the stock
    // SearchBar input (56dp minimum), which crops its decoration instead of shrinking it.
    AppCompactInputField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().appSearchElasticPress(),
        placeholder = placeholder,
        containerColor = if (containerColor == Color.Unspecified) AppSurfaceTokens.searchContainer() else containerColor,
        autoFocusEnabled = autoFocusEnabled,
        focusRequester = focusRequester,
        interactionSource = interactionSource,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onSearch() }),
        leadingIcon = {
            AppIcon(Icons.Default.Search, contentDescription = null,
                modifier = Modifier.padding(start = leadingIconHorizontalOffset).size(22.dp))
        },
        trailingIcon = if (showClearAction && query.isNotEmpty()) {
            { AppIconButton(onClick = onClear, modifier = Modifier.size(32.dp)) {
                AppIcon(Icons.Default.Clear, contentDescription = "清除搜索内容")
            } }
        } else null,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppSearchEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索",
    containerColor: Color = Color.Unspecified,
    centeredContent: Boolean = false,
    openOnFocus: Boolean = true,
    showPlaceholder: Boolean = true,
) {
    val nativeMiuix = isMiuixNonGlassEnabled()
    val hintColor = if (nativeMiuix) MiuixTheme.colorScheme.onSurfaceContainerHigh else AppContentColors.secondaryText()
    val shape = if (nativeMiuix) androidx.compose.foundation.shape.CircleShape
        else androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    val defaultContainerColor = if (nativeMiuix) MiuixTheme.colorScheme.surfaceContainerHigh
        else AppSurfaceTokens.searchContainer()
    // 输入区字号/字重统一跟随 bodyMedium（14sp），切主题时搜索框文字不再跳变。
    val labelStyle = MaterialTheme.typography.bodyMedium
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (nativeMiuix) SearchBarDefaults.InputFieldMinHeight else 40.dp)
            .then(if (nativeMiuix) Modifier else Modifier.appSearchElasticPress())
            .clip(shape)
            .background(if (containerColor == Color.Unspecified) defaultContainerColor else containerColor)
            .onFocusChanged { if (openOnFocus && it.isFocused) onClick() }
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = if (centeredContent) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (nativeMiuix) {
            top.yukonga.miuix.kmp.basic.Icon(
                imageVector = MiuixIcons.Basic.NativeSearch,
                contentDescription = if (showPlaceholder) null else "搜索",
                tint = hintColor,
            )
        } else {
            AppIcon(Icons.Default.Search, contentDescription = if (showPlaceholder) null else "搜索",
                tint = hintColor, modifier = Modifier.size(22.dp))
        }
        if (showPlaceholder) {
            Spacer(Modifier.width(8.dp))
            AppText(placeholder, color = hintColor, style = labelStyle,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun AdaptiveTextFieldRenderer(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    supportingText: @Composable (() -> Unit)? = null,
) {
    val nativeError = isMiuixNonGlassEnabled() && isError
    val errorColor = AppContentColors.error()
    Column(modifier = modifier.fillMaxWidth()) {
        com.android.bilix.app.core.ui.ProvideAppHapticScene(com.android.bilix.app.core.ui.AppHapticScene.TEXT) {
            MiuixTextField(
                value = value,
                onValueChange = onValueChange,
                // 原生输入框本身只在聚焦时绘制边框，错误态额外保留失焦后的轮廓。
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (nativeError) Modifier.squircleBorder(
                        width = 2.dp,
                        color = errorColor,
                        cornerRadius = MiuixTextFieldDefaults.CornerRadius,
                    ) else Modifier),
                label = label ?: placeholder.orEmpty(),
                useLabelAsPlaceholder = label == null,
                keyboardOptions = keyboardOptions,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                colors = MiuixTextFieldDefaults.textFieldColors(
                    labelColor = if (nativeError) errorColor else MiuixTheme.colorScheme.onSecondaryContainer,
                    borderColor = if (isError) {
                        errorColor
                    } else {
                        MiuixTheme.colorScheme.primary
                    },
                ),
            )
        }
        supportingText?.invoke()
    }
}

@Composable
private fun MiuixAdaptiveSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: String,
    containerColor: Color,
    height: androidx.compose.ui.unit.Dp,
    forceExpandedInput: Boolean = false,
    onSearch: () -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
) {
    if (forceExpandedInput) {
        InputField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = { onSearch() },
            expanded = true,
            onExpandedChange = {},
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            label = placeholder,
            color = containerColor,
            interactionSource = interactionSource,
        )
        return
    }
    var expanded by rememberSaveable {
        mutableStateOf(query.isNotBlank())
    }
    InputField(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = { onSearch() },
        expanded = expanded || query.isNotBlank(),
        onExpandedChange = { expanded = it },
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        label = placeholder,
        color = containerColor,
        interactionSource = interactionSource,
    )
}
