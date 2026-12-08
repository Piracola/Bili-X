package com.android.bilix.app.feature.settings.highlights

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.automirrored.rounded.KeyboardArrowRight
import com.android.bilix.app.core.ui.icons.outlined.AutoAwesome
import com.android.bilix.app.core.ui.icons.outlined.Cast
import com.android.bilix.app.core.ui.icons.outlined.DeleteSweep
import com.android.bilix.app.core.ui.icons.outlined.Download
import com.android.bilix.app.core.ui.icons.outlined.EditNote
import com.android.bilix.app.core.ui.icons.outlined.FavoriteBorder
import com.android.bilix.app.core.ui.icons.outlined.GridView
import com.android.bilix.app.core.ui.icons.outlined.Headphones
import com.android.bilix.app.core.ui.icons.outlined.HighQuality
import com.android.bilix.app.core.ui.icons.outlined.History
import com.android.bilix.app.core.ui.icons.outlined.Home
import com.android.bilix.app.core.ui.icons.outlined.Notifications
import com.android.bilix.app.core.ui.icons.outlined.Palette
import com.android.bilix.app.core.ui.icons.outlined.PlayCircle
import com.android.bilix.app.core.ui.icons.outlined.Speed
import com.android.bilix.app.core.ui.icons.outlined.Tune
import com.android.bilix.app.core.ui.icons.outlined.WatchLater
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.bilix.app.BuildConfig
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.store.UpdateHighlightsStore
import com.android.bilix.app.core.ui.AppChromeSizeTokens
import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.AppModalBottomSheet
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.AppSurfaceTokens
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.ui.LocalAppThemeConfig
import com.android.bilix.app.core.ui.components.AppButton
import com.android.bilix.app.core.ui.components.AppHorizontalDivider
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.appScrollBoundaryHaptics
import com.android.bilix.app.core.ui.components.appVerticalScroll as verticalScroll
import com.android.bilix.app.feature.settings.DonateDialog
import com.android.bilix.app.feature.settings.DonationDialogOrigin
import com.android.bilix.app.feature.settings.SettingsIconRole
import com.android.bilix.app.feature.settings.rememberSettingsSemanticIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

internal val LocalUpdateHighlightNavigator = staticCompositionLocalOf<(UpdateHighlightAction) -> Unit> { {} }

@Suppress("DEPRECATION")
private fun isExistingInstallation(context: Context): Boolean {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return info.lastUpdateTime > info.firstInstallTime
}

/**
 * Post-update congratulations & release highlights bottom sheet.
 *
 * Automatically appears once on an idle homepage after a version upgrade, congratulating the user
 * and previewing the latest release highlights with one-tap jump to each feature area.
 * Settings -> 关于 -> 本次更新 may reopen the same latest-release sheet at any time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdateHighlightsHost(
    allowAutomatic: Boolean = false,
    manualOpen: Boolean = false,
    onManualDismiss: () -> Unit = {},
    onNavigateToHighlight: ((UpdateHighlightAction) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val defaultNavigator = LocalUpdateHighlightNavigator.current
    val navigateToHighlight = onNavigateToHighlight ?: defaultNavigator
    // Observe lifecycle transitions even below STARTED, so a background pause cancels the invite delay.
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val canShowAutomatically = allowAutomatic && lifecycleState == Lifecycle.State.RESUMED
    val settings by remember(context) { SettingsManager.getAppThemeSettings(context) }
        .collectAsStateWithLifecycle(initialValue = null)
    val history by remember(context) { UpdateHighlightsStore.history(context) }
        .collectAsStateWithLifecycle(initialValue = UpdateHighlightHistory())
    var initialized by remember { mutableStateOf(false) }
    var automaticIds by rememberSaveable { mutableStateOf("") }
    var pendingBatchIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDonateDialog by rememberSaveable { mutableStateOf(false) }
    val donationOrigin = remember { DonationDialogOrigin() }
    val glassEnabled = LocalAppThemeConfig.current.liquidGlassEnabled

    LaunchedEffect(context, manualOpen) {
        // Manual browsing must not establish an upgrade baseline or consume automatic prompts.
        if (!manualOpen) {
            try {
                val existing = withContext(Dispatchers.IO) { isExistingInstallation(context) }
                UpdateHighlightsStore.prepare(context, BuildConfig.VERSION_CODE, existing)
                initialized = true
            } catch (_: IOException) {
                // Leave history untouched; the next entry can retry without repeated sheets.
            }
        }
    }
    val currentSettings = settings
    val pending = remember(history.pendingIds, currentSettings) {
        if (currentSettings == null) {
            emptyList()
        } else {
            resolveAutomaticReleaseHighlights(
                versionCode = BuildConfig.VERSION_CODE,
                pendingIds = history.pendingIds,
                settings = currentSettings,
            )
        }
    }
    LaunchedEffect(initialized, canShowAutomatically, pending, manualOpen) {
        if (!initialized || !canShowAutomatically || manualOpen || automaticIds.isNotEmpty() || pending.isEmpty()) {
            return@LaunchedEffect
        }
        delay(1_200)
        // Only record the pending batch locally until the user actually dismisses or acts on the sheet,
        // so a transient pause/route jitter right after reveal cannot permanently swallow the highlights.
        pendingBatchIds = history.pendingIds
        automaticIds = pending.joinToString(",") { it.id }
    }
    // Already enabled features need no invitation if the user later switches away again.
    LaunchedEffect(currentSettings, history.pendingIds) {
        if (currentSettings != null) {
            val activeIds = updateHighlightCatalog.filter {
                it.id in history.pendingIds && isUpdateHighlightAlreadyEnabled(it, currentSettings)
            }.map { it.id }.toSet()
            if (activeIds.isNotEmpty()) {
                try {
                    UpdateHighlightsStore.markPresented(context, activeIds)
                } catch (_: IOException) {
                    // Recheck on a later entry; already-enabled features are never invited.
                }
            }
        }
    }
    val features = if (manualOpen) {
        latestReleaseHighlights(BuildConfig.VERSION_CODE)
    } else {
        val ids = automaticIds.split(',').filter { it.isNotBlank() }.toSet()
        latestReleaseHighlights(BuildConfig.VERSION_CODE).filter { it.id in ids }
    }
    LaunchedEffect(manualOpen, features.map { it.id }) {
        if (manualOpen && features.isNotEmpty()) {
            try {
                UpdateHighlightsStore.markPresented(context, features.map { it.id }.toSet())
            } catch (_: IOException) {
                // Manual access remains available even if invitation history cannot be saved.
            }
        }
    }
    DonateDialog(
        visible = showDonateDialog,
        origin = donationOrigin,
        onDismiss = {
            showDonateDialog = false
            onManualDismiss()
        },
    )
    if ((!manualOpen && (!canShowAutomatically || automaticIds.isEmpty())) || currentSettings == null || showDonateDialog) return

    fun markAutomaticBatchConsumed() {
        val batchIds = pendingBatchIds.ifEmpty {
            automaticIds.split(',').filter { it.isNotBlank() }.toSet()
        }
        pendingBatchIds = emptySet()
        if (!manualOpen && batchIds.isNotEmpty()) {
            scope.launch {
                try {
                    UpdateHighlightsStore.markPresented(context, batchIds)
                } catch (_: IOException) {
                    // Retry on next entry if persistence fails.
                }
            }
        }
    }
    fun dismiss() {
        markAutomaticBatchConsumed()
        automaticIds = ""
        onManualDismiss()
    }

    val displayVersionName = remember { formatDisplayVersionName(BuildConfig.VERSION_NAME) }
    val maxScrollHeight = (LocalConfiguration.current.screenHeightDp * 0.56f).dp
    val entranceEnabled = LocalAppThemeConfig.current.uiEntranceAnimationEnabled
    val listScrollState = rememberScrollState()
    val primaryTextColor = AppContentColors.primaryText()
    val secondaryTextColor = AppContentColors.secondaryText()
    val buttonContainerColor = if (glassEnabled) {
        primaryTextColor.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    fun handleFeatureClick(feature: UpdateHighlight) {
        val action = feature.action ?: return
        when (action) {
            UpdateHighlightAction.OPEN_DONATE -> {
                markAutomaticBatchConsumed()
                automaticIds = ""
                showDonateDialog = true
            }
            else -> {
                dismiss()
                navigateToHighlight(action)
            }
        }
    }

    AppModalBottomSheet(onDismissRequest = ::dismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 20.dp),
        ) {
            // 简洁左对齐标题行：无闪星圆盘、无渐变光晕、无重复文案
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .gentleUpdateHighlightEntrance(index = 0, enabled = entranceEnabled),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = "更新内容",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryTextColor,
                )
                AppText(
                    text = "v$displayVersionName",
                    style = com.android.bilix.app.core.ui.appCompactChipBaseTextStyle(),
                    color = secondaryTextColor,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AppHorizontalDivider(
                thickness = 0.5.dp,
                color = AppSurfaceTokens.divider().copy(alpha = if (glassEnabled) 0.28f else 0.5f),
            )

            // 直接铺在弹窗底面的原生图文列表，无嵌套白盒、无彩色小方块
            val showTopFade by remember(listScrollState) {
                derivedStateOf { listScrollState.canScrollBackward }
            }
            val showBottomFade by remember(listScrollState) {
                derivedStateOf { listScrollState.canScrollForward }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = maxScrollHeight)
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithCache {
                        val fadeHeightPx = 22.dp.toPx()
                        val topFadeBrush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                1f to Color.Black,
                            ),
                            startY = 0f,
                            endY = fadeHeightPx,
                        )
                        val bottomFadeBrush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black,
                                1f to Color.Transparent,
                            ),
                            startY = (size.height - fadeHeightPx).coerceAtLeast(0f),
                            endY = size.height,
                        )
                        onDrawWithContent {
                            drawContent()
                            if (showTopFade && size.height > fadeHeightPx) {
                                drawRect(
                                    brush = topFadeBrush,
                                    topLeft = Offset.Zero,
                                    size = androidx.compose.ui.geometry.Size(size.width, fadeHeightPx),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            if (showBottomFade && size.height > fadeHeightPx) {
                                drawRect(
                                    brush = bottomFadeBrush,
                                    topLeft = Offset(0f, size.height - fadeHeightPx),
                                    size = androidx.compose.ui.geometry.Size(size.width, fadeHeightPx),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                    }
                    .appScrollBoundaryHaptics(listScrollState)
                    .verticalScroll(listScrollState)
                    .padding(vertical = 8.dp),
            ) {
                if (features.isEmpty()) {
                    AppText(
                        text = "当前版本暂无更新说明。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryTextColor,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 20.dp),
                    )
                } else {
                    features.forEachIndexed { index, feature ->
                        val clickable = feature.action != null
                        val statusHint = "已启用".takeIf {
                            isUpdateHighlightAlreadyEnabled(feature, currentSettings)
                        }
                        UpdateHighlightListRow(
                            feature = feature,
                            clickable = clickable,
                            statusHint = statusHint,
                            onClick = { handleFeatureClick(feature) },
                            modifier = Modifier.gentleUpdateHighlightEntrance(
                                index = index + 1,
                                enabled = entranceEnabled,
                            ),
                        )
                        if (index < features.lastIndex) {
                            AppHorizontalDivider(
                                modifier = Modifier.padding(start = 38.dp, end = 4.dp),
                                thickness = 0.5.dp,
                                color = AppSurfaceTokens.divider().copy(alpha = if (glassEnabled) 0.22f else 0.36f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 克制的原生底部按钮
            AppButton(
                onClick = ::dismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppChromeSizeTokens.MinimumTouchTarget)
                    .gentleUpdateHighlightEntrance(
                        index = (features.size + 1).coerceAtMost(6),
                        enabled = entranceEnabled,
                    ),
                shape = AppShapes.container(ContainerLevel.Card),
                containerColor = buttonContainerColor,
                contentColor = primaryTextColor,
            ) {
                AppText(
                    text = "关闭",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = primaryTextColor,
                )
            }
        }
    }
}

private val UpdateHighlightGentleEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 舒缓入场：仅首次挂载播放一次，全部变换在 graphicsLayer 阶段读取，不触发重组。
 */
private fun Modifier.gentleUpdateHighlightEntrance(
    index: Int,
    enabled: Boolean,
): Modifier = composed {
    val progress = remember(enabled) { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(enabled) {
        if (!enabled) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val staggerDelayMs = (index.coerceAtLeast(0).coerceAtMost(6) * 45L)
        if (staggerDelayMs > 0L) delay(staggerDelayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 380,
                easing = UpdateHighlightGentleEaseOut,
            ),
        )
    }
    this.graphicsLayer {
        val t = progress.value
        alpha = t
        translationY = (1f - t) * 10.dp.toPx()
    }
}

@Composable
private fun UpdateHighlightListRow(
    feature: UpdateHighlight,
    clickable: Boolean,
    statusHint: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryTextColor = AppContentColors.primaryText()
    val secondaryTextColor = AppContentColors.secondaryText()
    val rowShape = AppShapes.container(ContainerLevel.Field)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .then(
                if (clickable) Modifier.clickable(onClickLabel = feature.actionLabel, onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppIcon(
            imageVector = resolveUpdateHighlightIcon(feature),
            contentDescription = null,
            tint = secondaryTextColor,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            AppText(
                text = feature.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = primaryTextColor,
            )
            AppText(
                text = feature.description,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = secondaryTextColor,
            )
            statusHint?.let { hint ->
                AppText(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryTextColor,
                )
            }
        }

        if (clickable) {
            AppIcon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = secondaryTextColor.copy(alpha = 0.55f),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp),
            )
        }
    }
}

@Composable
private fun resolveUpdateHighlightIcon(feature: UpdateHighlight): ImageVector = when (feature.icon) {
    UpdateHighlightIcon.SPEED -> Icons.Outlined.Speed
    UpdateHighlightIcon.CONTENT_CUT -> Icons.Outlined.EditNote
    UpdateHighlightIcon.CAST -> Icons.Outlined.Cast
    UpdateHighlightIcon.WIDGETS -> Icons.Outlined.GridView
    UpdateHighlightIcon.AUTO_FIX_HIGH -> Icons.Outlined.HighQuality
    UpdateHighlightIcon.CLEANING_SERVICES -> Icons.Outlined.DeleteSweep
    UpdateHighlightIcon.PALETTE -> Icons.Outlined.Palette
    UpdateHighlightIcon.FAVORITE -> Icons.Outlined.FavoriteBorder
    UpdateHighlightIcon.DOWNLOAD -> Icons.Outlined.Download
    UpdateHighlightIcon.HEADPHONES -> Icons.Outlined.Headphones
    UpdateHighlightIcon.HISTORY -> Icons.Outlined.History
    UpdateHighlightIcon.WATCH_LATER -> Icons.Outlined.WatchLater
    UpdateHighlightIcon.NOTIFICATIONS -> Icons.Outlined.Notifications
    UpdateHighlightIcon.PLAY_CIRCLE -> Icons.Outlined.PlayCircle
    UpdateHighlightIcon.HOME -> Icons.Outlined.Home
    UpdateHighlightIcon.TUNE -> Icons.Outlined.Tune
    UpdateHighlightIcon.FOLDABLE_HINGE -> rememberSettingsSemanticIcon(SettingsIconRole.FOLDABLE_UNFOLD_EFFECT)
    UpdateHighlightIcon.PREDICTIVE_BACK_GESTURE -> rememberSettingsSemanticIcon(SettingsIconRole.PREDICTIVE_BACK_GESTURE)
    UpdateHighlightIcon.VIDEO_COMPANION -> rememberSettingsSemanticIcon(SettingsIconRole.VIDEO_COMPANION)
    UpdateHighlightIcon.PLAYBACK_QUEUE -> rememberSettingsSemanticIcon(SettingsIconRole.AUTO_PLAY_NEXT)
    UpdateHighlightIcon.CREATOR_PROFILE -> rememberSettingsSemanticIcon(SettingsIconRole.HOME_UP_AVATAR)
    UpdateHighlightIcon.TOGGLE_SWITCH -> rememberSettingsSemanticIcon(SettingsIconRole.HAPTIC_SCENE_CONTROLS)
    null -> when (feature.action) {
        UpdateHighlightAction.OPEN_DONATE -> Icons.Outlined.FavoriteBorder
        UpdateHighlightAction.OPEN_PLUGINS_SETTINGS -> Icons.Outlined.Speed
        UpdateHighlightAction.OPEN_DOWNLOAD_LIST -> Icons.Outlined.Download
        UpdateHighlightAction.OPEN_ICON_SETTINGS,
        UpdateHighlightAction.OPEN_APPEARANCE_SETTINGS,
        UpdateHighlightAction.OPEN_IMAGE_DISPLAY_SETTINGS -> Icons.Outlined.Palette
        UpdateHighlightAction.OPEN_LISTEN_VIDEO -> Icons.Outlined.Headphones
        UpdateHighlightAction.OPEN_PERSONAL_RECAP -> Icons.Outlined.History
        UpdateHighlightAction.OPEN_WATCH_LATER -> Icons.Outlined.WatchLater
        UpdateHighlightAction.OPEN_CUSTOM_PUSH_SETTINGS -> Icons.Outlined.Notifications
        UpdateHighlightAction.OPEN_PLAYBACK_SETTINGS,
        UpdateHighlightAction.OPEN_DECODER_SETTINGS -> Icons.Outlined.PlayCircle
        UpdateHighlightAction.OPEN_HOME_SETTINGS,
        UpdateHighlightAction.OPEN_BOTTOM_BAR_SETTINGS -> Icons.Outlined.Home
        UpdateHighlightAction.OPEN_STORAGE_SETTINGS -> Icons.Outlined.DeleteSweep
        UpdateHighlightAction.OPEN_SETTINGS -> Icons.Outlined.Tune
        null -> Icons.Outlined.AutoAwesome
    }
}
