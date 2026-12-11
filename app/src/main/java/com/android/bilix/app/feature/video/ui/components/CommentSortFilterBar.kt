package com.android.bilix.app.feature.video.ui.components

import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.AppSurfaceTokens
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppSegmentOption
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.AppThemeAdaptiveTabRow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.android.bilix.app.core.ui.components.AppIconButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.bilix.app.core.ui.AppChromeSizeTokens
import com.android.bilix.app.core.util.FormatUtils
import com.android.bilix.app.feature.home.components.BottomBarLiquidSegmentedControl
import com.android.bilix.app.feature.home.components.LocalFloatingBottomBarSingleDragRecoil
import com.android.bilix.app.feature.video.viewmodel.CommentSortMode
import top.yukonga.miuix.kmp.blur.Backdrop as MiuixBackdrop
import kotlin.math.ceil

internal data class CommentSortSegmentedControlSpec(
    val itemWidthDp: Int,
    val heightDp: Int,
    val indicatorHeightDp: Int
)

internal fun resolveCommentSortSegmentedControlSpec(
    itemCount: Int,
    liquidGlassEnabled: Boolean = false,
): CommentSortSegmentedControlSpec {
    return CommentSortSegmentedControlSpec(
        // The outer header and inner dock must shrink together. Native defaults stay intact.
        itemWidthDp = if (liquidGlassEnabled || itemCount >= 4) 56 else 66,
        heightDp = AppChromeSizeTokens.BottomBarMatchedSegmentedControlHeightDp,
        indicatorHeightDp = AppChromeSizeTokens.BottomBarMatchedSegmentedIndicatorHeightDp,
    )
}

internal fun hasCommentSortIndicatorScaleClearance(
    containerHeightDp: Int,
    indicatorHeightDp: Int
): Boolean {
    val geometry = com.android.bilix.app.core.ui.resolveMatchedLiquidIndicatorGeometry(
        dockHeightDp = containerHeightDp.toFloat(),
        indicatorHeightDp = indicatorHeightDp.toFloat(),
    )
    return geometry.pressedHeightDp > containerHeightDp
}

internal fun resolveCommentSortDockViewportOverflowDp(
    containerHeightDp: Int,
    indicatorHeightDp: Int,
): Int {
    val geometry = com.android.bilix.app.core.ui.resolveMatchedLiquidIndicatorGeometry(
        dockHeightDp = containerHeightDp.toFloat(),
        indicatorHeightDp = indicatorHeightDp.toFloat(),
    )
    return ceil(
        ((geometry.pressedHeightDp - containerHeightDp) / 2f).coerceAtLeast(0f)
    ).toInt()
}

/**
 * 评论列表标题。
 */
@Composable
fun CommentListHeader(
    count: Int,
    title: String = "评论",
    modifier: Modifier = Modifier,
    liquidGlassEffectsEnabled: Boolean = true,
    compactTypography: Boolean = false,
) {
    val liquidGlassEnabled = com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled &&
        liquidGlassEffectsEnabled
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CommentListTitle(
            title = title,
            count = count,
            liquidGlassEnabled = liquidGlassEnabled,
            compactTypography = compactTypography,
        )
    }
}

@Composable
internal fun CommentListTitle(
    title: String,
    count: Int,
    liquidGlassEnabled: Boolean,
    compactTypography: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // 紧凑字阶用于玻璃评论栏与详情页共享浮动评论栏；关闭玻璃的原生列表栏默认保持
    // MD3/Miuix 原字阶，只有明确传入 compactTypography 的调用点才跟随紧凑字阶。
    val compact = liquidGlassEnabled || compactTypography
    val titleStyle = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
    val countStyle = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium
    val titleWeight = if (compact) FontWeight.SemiBold else FontWeight.Bold
    val appearance = rememberVideoCommentAppearance()
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        AppText(
            text = title,
            style = titleStyle,
            fontWeight = titleWeight,
            color = appearance.primaryTextColor,
            modifier = Modifier.alignByBaseline(),
        )
        Spacer(modifier = Modifier.width(6.dp))
        AppText(
            text = FormatUtils.formatStat(count.toLong()),
            style = countStyle,
            fontWeight = FontWeight.Normal,
            color = appearance.secondaryTextColor,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/**
 * 同时展示评论标题和排序控件的通用列表栏，用于不使用详情页顶栏的评论界面。
 */
@Composable
fun CommentSortHeader(
    count: Int,
    sortMode: CommentSortMode,
    onSortModeChange: (CommentSortMode) -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: (() -> Unit)? = null,
    compactTypography: Boolean = false,
    /** 收起进度 0..1，0 = 完全可见；排序与搜索入口随评论列表下滑渐隐。 */
    collapseProgress: () -> Float = { 0f },
) {
    val sortModes = remember { listOf(CommentSortMode.HOT, CommentSortMode.NEWEST) }
    val liquidGlassEnabled = com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled
    val spec = remember(sortModes.size, liquidGlassEnabled) {
        resolveCommentSortSegmentedControlSpec(sortModes.size, liquidGlassEnabled)
    }
    // 圆形底色跟随统一设置：玻璃主题用主题表面色，其它主题用扁平着色。
    val searchButtonBackground = if (liquidGlassEnabled) {
        AppSurfaceTokens.surfaceContainer().copy(alpha = 0.55f)
    } else {
        AppContentColors.secondaryText().copy(alpha = 0.12f)
    }
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp)
            .graphicsLayer {
                // 渐隐渐显：下滑收起时排序与搜索入口一起淡出，回到顶部再淡入。
                val progress = collapseProgress().coerceIn(0f, 1f)
                alpha = 1f - progress
            },
        itemVerticalAlignment = Alignment.CenterVertically,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CommentListTitle(
            title = "评论",
            count = count,
            liquidGlassEnabled = liquidGlassEnabled,
            compactTypography = compactTypography,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onSearchClick != null) {
                AppIconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(spec.heightDp.dp)
                        .clip(CircleShape)
                        .background(
                            color = searchButtonBackground,
                            shape = CircleShape,
                        ),
                ) {
                    AppIcon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "搜索评论",
                        modifier = Modifier.size(18.dp),
                        tint = AppContentColors.secondaryText(),
                    )
                }
            }
            val sortOptions = remember(sortModes) {
                sortModes.map { AppSegmentOption(it, it.label) }
            }
            Box(
                modifier = Modifier.width((spec.itemWidthDp * sortModes.size).dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                AppThemeAdaptiveTabRow(
                    // Glass indicator fills the measured slot; native geometry keeps its defaults.
                    liquidGlassAdaptIndicatorToLabel = !com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled,
                    role = com.android.bilix.app.core.ui.components.AppTabRowRole.FILTER,
                    options = sortOptions,
                    selectedValue = sortMode,
                    onSelectionChange = onSortModeChange,
                    modifier = Modifier.fillMaxWidth(),
                    height = spec.heightDp.dp,
                    indicatorHeight = spec.indicatorHeightDp.dp,
                    labelFontSize = com.android.bilix.app.core.ui.appTabLabelFontSize(),
                    compactMiuixWhenTwoOptions = true,
                    // 排序栏固定为两个槽位，玻璃指示器拖动放大时需要越过轨道边缘绘制。
                    forceEqualWidth = liquidGlassEnabled,
                    dragSelectionEnabled = true,
                    tapPressRefractionEnabled = false,
                )
            }
        }
    }
}

/**
 * 评论排序分段控件，放置在详情页顶栏的“评论”标签右侧。
 */
@Composable
fun CommentSortFilterBar(
    sortMode: CommentSortMode,
    onSortModeChange: (CommentSortMode) -> Unit,
    modifier: Modifier = Modifier,
    miuixBackdrop: MiuixBackdrop? = null,
    liquidGlassEffectsEnabled: Boolean = true,
    onSearchClick: (() -> Unit)? = null,
    /** 收起进度 0..1，0 = 完全可见；排序与搜索入口随评论列表下滑渐隐。 */
    collapseProgress: () -> Float = { 0f },
) {
    val sortModes = remember { listOf(CommentSortMode.HOT, CommentSortMode.NEWEST) }
    val liquidGlassEnabled = com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled &&
        liquidGlassEffectsEnabled
    val spec = remember(sortModes.size, liquidGlassEnabled) {
        resolveCommentSortSegmentedControlSpec(sortModes.size, liquidGlassEnabled)
    }
    // 圆形底色跟随统一设置：玻璃主题用主题表面色，其它主题用扁平着色。
    val searchButtonBackground = if (liquidGlassEnabled) {
        AppSurfaceTokens.surfaceContainer().copy(alpha = 0.55f)
    } else {
        AppContentColors.secondaryText().copy(alpha = 0.12f)
    }
    Row(
        modifier = modifier.graphicsLayer {
            // 渐隐渐显：下滑收起时排序与搜索入口一起淡出，回到顶部再淡入。
            val progress = collapseProgress().coerceIn(0f, 1f)
            alpha = 1f - progress
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (onSearchClick != null) {
            AppIconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .size(spec.heightDp.dp)
                    .clip(CircleShape)
                    .background(
                        color = searchButtonBackground,
                        shape = CircleShape,
                    ),
            ) {
                AppIcon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "搜索评论",
                    modifier = Modifier.size(18.dp),
                    tint = AppContentColors.secondaryText(),
                )
            }
        }
        val sortLabels = remember(sortModes) { sortModes.map { it.label } }
        Box(
            modifier = Modifier.requiredWidth((spec.itemWidthDp * sortModes.size).dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            CommentSegmentedControl(
                items = sortLabels,
                selectedIndex = sortModes.indexOf(sortMode).coerceAtLeast(0),
                onScaleChange = { index ->
                    sortModes.getOrNull(index)?.let(onSortModeChange)
                },
                modifier = Modifier.fillMaxWidth(),
                miuixBackdrop = miuixBackdrop,
                liquidGlassEffectsEnabled = liquidGlassEffectsEnabled,
            )
        }
    }
}

/**
 * Bottom-bar matched segmented control.
 */
@Composable
fun CommentSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onScaleChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    miuixBackdrop: MiuixBackdrop? = null,
    liquidGlassEffectsEnabled: Boolean = true,
) {
    val liquidGlassEnabled = com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled &&
        liquidGlassEffectsEnabled
    val spec = remember(items.size, liquidGlassEnabled) {
        resolveCommentSortSegmentedControlSpec(items.size, liquidGlassEnabled)
    }
    // 两格排序指示器保留甩尾，拖动回缩只恢复尺寸。
    val singleDragRecoil = LocalFloatingBottomBarSingleDragRecoil.current || (liquidGlassEnabled && items.size == 2)
    CompositionLocalProvider(LocalFloatingBottomBarSingleDragRecoil provides singleDragRecoil) {
        BottomBarLiquidSegmentedControl(
            // Glass indicator fills the measured slot; native geometry keeps its defaults.
            liquidGlassAdaptIndicatorToLabel = !com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled,
            items = items,
            selectedIndex = selectedIndex,
            onSelected = onScaleChange,
            itemWidth = spec.itemWidthDp.dp,
            height = spec.heightDp.dp,
            indicatorHeight = spec.indicatorHeightDp.dp,
            labelFontSize = com.android.bilix.app.core.ui.appTabLabelFontSize(),
            modifier = modifier,
            miuixBackdrop = miuixBackdrop,
            liquidGlassEffectsEnabled = liquidGlassEffectsEnabled,
            dragSelectionEnabled = items.size > 1,
            tapPressRefractionEnabled = true,
            // The header and child share this material-specific slot width. Keep native
            // Miuix evenly divided in its original 66dp slots when the outer track is transparent.
            forceEqualWidth = true,
        )
    }
}
