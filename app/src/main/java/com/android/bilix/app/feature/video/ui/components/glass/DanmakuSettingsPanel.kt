package com.android.bilix.app.feature.video.ui.components.glass

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.android.bilix.app.core.store.DanmakuPanelWidthMode
import com.android.bilix.app.core.store.DanmakuSettingsScope
import com.android.bilix.app.core.store.PortraitDanmakuDisplayAreaMode
import com.android.bilix.app.core.theme.resolveAccessibleContainerColors
import com.android.bilix.app.feature.video.danmaku.DanmakuBlockRuleSections
import com.android.bilix.app.feature.video.danmaku.mergeDanmakuBlockRuleSections
import com.android.bilix.app.feature.video.danmaku.parseDanmakuBlockRules
import com.android.bilix.app.feature.video.danmaku.partitionDanmakuBlockRules
import com.android.bilix.app.feature.video.ui.components.DanmakuSliderParameter
import kotlin.math.roundToInt

private const val FULLSCREEN_DANMAKU_PANEL_WIDTH_FRACTION = 0.45f
private const val FULLSCREEN_DANMAKU_PANEL_MIN_WIDTH_DP = 380
private const val FULLSCREEN_DANMAKU_PANEL_MAX_WIDTH_DP = 440
private const val WIDE_INLINE_DANMAKU_PANEL_MAX_WIDTH_DP = 640
private const val WIDE_INLINE_DANMAKU_PANEL_SCREEN_WIDTH_DP = 840

enum class DanmakuSettingsPanelAnchor {
    Center,
    End,
    Bottom
}

data class DanmakuSettingsPanelSurfaceColors(
    val panelColor: Color,
    val itemColor: Color,
    val titleColor: Color,
    val supportingColor: Color,
    val dividerColor: Color,
    val badgeBackgroundColor: Color,
    val badgeBorderColor: Color,
    val badgeContentColor: Color,
    val sliderActiveTrackColor: Color,
    val sliderInactiveTrackColor: Color,
    val sliderActiveTickColor: Color,
    val sliderInactiveTickColor: Color,
    val sliderThumbColor: Color,
    val resetButtonColor: Color,
    val resetButtonBackgroundColor: Color,
    val fieldBorderColor: Color,
    val fieldBackgroundColor: Color
)

internal fun resolveDanmakuSettingsPanelSurfaceColors(
    colorScheme: ColorScheme
): DanmakuSettingsPanelSurfaceColors {
    val isDark = colorScheme.surface.luminance() < 0.5f
    val titleColor = colorScheme.onSurface
    val supportingColor = colorScheme.onSurfaceVariant.copy(
        alpha = if (isDark) 0.78f else 0.72f
    )
    val panelColor = if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surface
    }
    val itemColor = if (isDark) {
        colorScheme.surfaceContainer
    } else {
        colorScheme.surfaceContainerLowest
    }
    val badgeColors = resolveAccessibleContainerColors(
        containerColor = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.85f),
        contentColor = if (isDark) colorScheme.primary else colorScheme.onPrimaryContainer,
        backgroundColor = itemColor,
        fallbackContentColors = listOf(colorScheme.onSurface, colorScheme.onBackground),
    )

    // 深色：高对比容器；浅色：纯 surface + 低阴影，避免发灰糊成一团
    return DanmakuSettingsPanelSurfaceColors(
        panelColor = panelColor,
        itemColor = itemColor,
        titleColor = titleColor,
        supportingColor = supportingColor,
        dividerColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
        badgeBackgroundColor = badgeColors.containerColor,
        badgeBorderColor = colorScheme.primary.copy(alpha = if (isDark) 0.45f else 0.28f),
        badgeContentColor = badgeColors.contentColor,
        sliderActiveTrackColor = colorScheme.primary,
        sliderInactiveTrackColor = colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.85f else 1f),
        sliderActiveTickColor = colorScheme.primary.copy(alpha = 0.4f),
        sliderInactiveTickColor = colorScheme.onSurface.copy(alpha = if (isDark) 0.18f else 0.12f),
        sliderThumbColor = colorScheme.primary,
        resetButtonColor = colorScheme.onSurfaceVariant,
        resetButtonBackgroundColor = colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
        fieldBorderColor = colorScheme.outline.copy(alpha = if (isDark) 0.45f else 0.35f),
        fieldBackgroundColor = if (isDark) {
            colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
        } else {
            colorScheme.surfaceContainerLow
        }
    )
}

internal fun resolveDanmakuBlockManagerSections(blockRulesRaw: String): DanmakuBlockRuleSections {
    return partitionDanmakuBlockRules(parseDanmakuBlockRules(blockRulesRaw))
}

internal fun persistDanmakuBlockManagerSections(sections: DanmakuBlockRuleSections): String {
    return mergeDanmakuBlockRuleSections(
        keywordRules = sections.keywordRules,
        regexRules = sections.regexRules,
        userHashRules = sections.userHashRules
    ).joinToString(separator = "\n")
}

internal fun resolveDanmakuBlockRuleCount(sections: DanmakuBlockRuleSections): Int {
    return sections.keywordRules.size + sections.regexRules.size + sections.userHashRules.size
}

internal fun resolveDanmakuBlockRuleBadgeText(count: Int): String {
    if (count <= 0) return "0"
    return if (count > 99) "99+" else count.toString()
}

internal fun resolveDanmakuBlockManagerTabLabel(label: String, count: Int): String {
    return if (count > 0) "$label $count" else label
}

enum class DanmakuSettingsPanelPresentation {
    CenteredDialog,
    BottomSheet
}

data class DanmakuSettingsPanelLayoutPolicy(
    val presentation: DanmakuSettingsPanelPresentation,
    val anchor: DanmakuSettingsPanelAnchor,
    val horizontalPaddingDp: Int,
    val bottomPaddingDp: Int,
    val minWidthDp: Int,
    val maxWidthDp: Int,
    val maxHeightDp: Int
)

fun resolveDanmakuSettingsPanelLayoutPolicy(
    isFullscreen: Boolean,
    screenWidthDp: Int,
    screenHeightDp: Int,
    fullscreenWidthMode: DanmakuPanelWidthMode = DanmakuPanelWidthMode.THIRD
): DanmakuSettingsPanelLayoutPolicy {
    if (isFullscreen) {
        val availableWidthDp = (screenWidthDp - 24).coerceAtLeast(0)
        val resolvedWidth = (
            availableWidthDp * FULLSCREEN_DANMAKU_PANEL_WIDTH_FRACTION
            )
            .roundToInt()
            .coerceIn(
                FULLSCREEN_DANMAKU_PANEL_MIN_WIDTH_DP,
                FULLSCREEN_DANMAKU_PANEL_MAX_WIDTH_DP
            )
        return DanmakuSettingsPanelLayoutPolicy(
            presentation = DanmakuSettingsPanelPresentation.CenteredDialog,
            anchor = DanmakuSettingsPanelAnchor.End,
            horizontalPaddingDp = 10,
            bottomPaddingDp = 0,
            minWidthDp = resolvedWidth,
            maxWidthDp = resolvedWidth,
            maxHeightDp = (screenHeightDp - 20).coerceIn(320, 560)
        )
    }

    if (
        screenWidthDp >= WIDE_INLINE_DANMAKU_PANEL_SCREEN_WIDTH_DP &&
        screenWidthDp > screenHeightDp
    ) {
        return DanmakuSettingsPanelLayoutPolicy(
            presentation = DanmakuSettingsPanelPresentation.CenteredDialog,
            anchor = DanmakuSettingsPanelAnchor.Center,
            horizontalPaddingDp = 24,
            bottomPaddingDp = 0,
            minWidthDp = 520,
            maxWidthDp = minOf(
                WIDE_INLINE_DANMAKU_PANEL_MAX_WIDTH_DP,
                (screenWidthDp - 48).coerceAtLeast(520)
            ),
            maxHeightDp = (screenHeightDp - 96).coerceIn(420, 560)
        )
    }

    val horizontalPaddingDp = if (screenWidthDp >= 600) 24 else 16
    val maxHeightDp = (screenHeightDp - 72).coerceIn(420, 560)

    return DanmakuSettingsPanelLayoutPolicy(
        presentation = DanmakuSettingsPanelPresentation.BottomSheet,
        anchor = DanmakuSettingsPanelAnchor.Bottom,
        horizontalPaddingDp = horizontalPaddingDp,
        bottomPaddingDp = 20,
        minWidthDp = 0,
        maxWidthDp = maxOf(520, screenWidthDp - horizontalPaddingDp * 2),
        maxHeightDp = maxHeightDp
    )
}

internal fun shouldDismissDanmakuSettingsPanelFromBackdropGesture(
    maxDragDistancePx: Float,
    touchSlopPx: Float
): Boolean {
    return maxDragDistancePx <= touchSlopPx
}

/**
 * Danmaku Settings Panel
 *
 * A modern, visually appealing panel for configuring danmaku settings:
 * - Opacity
 * - Font scale
 * - Speed
 * - Display area
 *
 * Requirement Reference: AC2.4 - Reusable DanmakuSettingsPanel
 */

fun applyDanmakuSliderPreview(
    manager: com.android.bilix.app.feature.video.danmaku.DanmakuManager,
    parameter: DanmakuSliderParameter,
    value: Float,
) {
    when (parameter) {
        DanmakuSliderParameter.OPACITY -> manager.opacity = value
        DanmakuSliderParameter.FONT_SCALE -> manager.fontScale = value
        DanmakuSliderParameter.FONT_WEIGHT -> manager.fontWeight = value.roundToInt()
        DanmakuSliderParameter.SPEED -> manager.speedFactor = value
        DanmakuSliderParameter.DISPLAY_AREA -> manager.displayArea = value
        DanmakuSliderParameter.STROKE_WIDTH -> manager.strokeWidth = value
        DanmakuSliderParameter.LINE_HEIGHT -> manager.lineHeight = value
        DanmakuSliderParameter.SCROLL_DURATION -> manager.scrollDurationSeconds = value
        DanmakuSliderParameter.STATIC_DURATION -> manager.staticDurationSeconds = value
    }
}

@Composable
fun DanmakuSettingsPanel(
    isFullscreen: Boolean = true,
    settingsScope: DanmakuSettingsScope = DanmakuSettingsScope.PORTRAIT,
    opacity: Float,
    fontScale: Float,
    showAdvancedSection: Boolean = false,
    fontWeight: Int = 5,
    speed: Float,
    timeOffsetMs: Long = 0L,
    onTimeOffsetMsChange: (Long) -> Unit = {},
    onExportDanmaku: ((com.android.bilix.app.feature.video.danmaku.DanmakuExportFormat) -> Unit)? = null,
    displayArea: Float = 0.5f,
    strokeWidth: Float = 1.5f,
    textColor: Int = 0,
    lineHeight: Float = 1.6f,
    scrollDurationSeconds: Float = 7.0f,
    staticDurationSeconds: Float = 4.0f,
    scrollFixedVelocity: Boolean = false,
    staticDanmakuToScroll: Boolean = false,
    massiveMode: Boolean = false,
    mergeDuplicates: Boolean = true,
    duplicateMergeWindowMs: Int = 15_000,
    duplicateMergeCountThreshold: Int = 2,
    allowScroll: Boolean = true,
    allowTop: Boolean = true,
    allowBottom: Boolean = true,
    allowColorful: Boolean = true,
    allowSpecial: Boolean = true,
    weightFilterLevel: Int = 0,
    hideInteractiveCommands: Boolean = false,
    showBlockRuleEditor: Boolean = false,
    showSmartOcclusionSection: Boolean = false,
    blockRulesRaw: String = "",
    smartOcclusion: Boolean = true,
    fullscreenWidthMode: DanmakuPanelWidthMode = DanmakuPanelWidthMode.THIRD,
    portraitDisplayAreaMode: PortraitDanmakuDisplayAreaMode =
        PortraitDanmakuDisplayAreaMode.SCREEN_TOP,
    onSliderPreview: ((DanmakuSliderParameter, Float) -> Unit)? = null,
    onOpacityChange: (Float) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onFontWeightChange: (Int) -> Unit = {},
    onSpeedChange: (Float) -> Unit,
    onDisplayAreaChange: (Float) -> Unit = {},
    onStrokeWidthChange: (Float) -> Unit = {},
    onTextColorChange: (Int) -> Unit = {},
    onLineHeightChange: (Float) -> Unit = {},
    onScrollDurationSecondsChange: (Float) -> Unit = {},
    onStaticDurationSecondsChange: (Float) -> Unit = {},
    onScrollFixedVelocityChange: (Boolean) -> Unit = {},
    onStaticDanmakuToScrollChange: (Boolean) -> Unit = {},
    onMassiveModeChange: (Boolean) -> Unit = {},
    onMergeDuplicatesChange: (Boolean) -> Unit = {},
    onDuplicateMergeWindowMsChange: (Int) -> Unit = {},
    onDuplicateMergeCountThresholdChange: (Int) -> Unit = {},
    onAllowScrollChange: (Boolean) -> Unit = {},
    onAllowTopChange: (Boolean) -> Unit = {},
    onAllowBottomChange: (Boolean) -> Unit = {},
    onAllowColorfulChange: (Boolean) -> Unit = {},
    onAllowSpecialChange: (Boolean) -> Unit = {},
    onWeightFilterLevelChange: (Int) -> Unit = {},
    onHideInteractiveCommandsChange: (Boolean) -> Unit = {},
    onBlockRulesRawChange: (String) -> Unit = {},
    onSmartOcclusionChange: (Boolean) -> Unit = {},
    onFullscreenWidthModeChange: (DanmakuPanelWidthMode) -> Unit = {},
    onPortraitDisplayAreaModeChange: (PortraitDanmakuDisplayAreaMode) -> Unit = {},
    onShowDanmakuPool: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    com.android.bilix.app.feature.video.ui.components.DanmakuSettingsPanel(
        isFullscreen = isFullscreen,
        settingsScope = settingsScope,
        opacity = opacity,
        fontScale = fontScale,
        showAdvancedSection = showAdvancedSection,
        fontWeight = fontWeight,
        speed = speed,
        timeOffsetMs = timeOffsetMs,
        onTimeOffsetMsChange = onTimeOffsetMsChange,
        onExportDanmaku = onExportDanmaku,
        displayArea = displayArea,
        strokeWidth = strokeWidth,
        textColor = textColor,
        lineHeight = lineHeight,
        scrollDurationSeconds = scrollDurationSeconds,
        staticDurationSeconds = staticDurationSeconds,
        scrollFixedVelocity = scrollFixedVelocity,
        staticDanmakuToScroll = staticDanmakuToScroll,
        massiveMode = massiveMode,
        mergeDuplicates = mergeDuplicates,
        duplicateMergeWindowMs = duplicateMergeWindowMs,
        duplicateMergeCountThreshold = duplicateMergeCountThreshold,
        allowScroll = allowScroll,
        allowTop = allowTop,
        allowBottom = allowBottom,
        allowColorful = allowColorful,
        allowSpecial = allowSpecial,
        weightFilterLevel = weightFilterLevel,
        hideInteractiveCommands = hideInteractiveCommands,
        showBlockRuleEditor = showBlockRuleEditor,
        showSmartOcclusionSection = showSmartOcclusionSection,
        blockRulesRaw = blockRulesRaw,
        smartOcclusion = smartOcclusion,
        fullscreenWidthMode = fullscreenWidthMode,
        portraitDisplayAreaMode = portraitDisplayAreaMode,
        onSliderPreview = onSliderPreview,
        onOpacityChange = onOpacityChange,
        onFontScaleChange = onFontScaleChange,
        onFontWeightChange = onFontWeightChange,
        onSpeedChange = onSpeedChange,
        onDisplayAreaChange = onDisplayAreaChange,
        onStrokeWidthChange = onStrokeWidthChange,
        onTextColorChange = onTextColorChange,
        onLineHeightChange = onLineHeightChange,
        onScrollDurationSecondsChange = onScrollDurationSecondsChange,
        onStaticDurationSecondsChange = onStaticDurationSecondsChange,
        onScrollFixedVelocityChange = onScrollFixedVelocityChange,
        onStaticDanmakuToScrollChange = onStaticDanmakuToScrollChange,
        onMassiveModeChange = onMassiveModeChange,
        onMergeDuplicatesChange = onMergeDuplicatesChange,
        onDuplicateMergeWindowMsChange = onDuplicateMergeWindowMsChange,
        onDuplicateMergeCountThresholdChange = onDuplicateMergeCountThresholdChange,
        onAllowScrollChange = onAllowScrollChange,
        onAllowTopChange = onAllowTopChange,
        onAllowBottomChange = onAllowBottomChange,
        onAllowColorfulChange = onAllowColorfulChange,
        onAllowSpecialChange = onAllowSpecialChange,
        onWeightFilterLevelChange = onWeightFilterLevelChange,
        onHideInteractiveCommandsChange = onHideInteractiveCommandsChange,
        onBlockRulesRawChange = onBlockRulesRawChange,
        onSmartOcclusionChange = onSmartOcclusionChange,
        onFullscreenWidthModeChange = onFullscreenWidthModeChange,
        onPortraitDisplayAreaModeChange = onPortraitDisplayAreaModeChange,
        onShowDanmakuPool = onShowDanmakuPool,
        onDismiss = onDismiss,
    )
}
