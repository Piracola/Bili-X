package com.android.bilix.app.feature.video.ui.overlay

import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.components.AppHorizontalDivider

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import com.android.bilix.app.core.ui.components.appVerticalScroll as verticalScroll
import androidx.compose.material3.MaterialTheme
import com.android.bilix.app.core.ui.components.AppSurface
import com.android.bilix.app.core.ui.components.AppSwitch
import com.android.bilix.app.core.ui.components.AppText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.android.bilix.app.feature.video.subtitle.PiliSubtitleSessions
import com.android.bilix.app.feature.video.subtitle.PiliStyledSubtitleText
import com.android.bilix.app.feature.video.subtitle.SubtitleToolsStore
import com.android.bilix.app.feature.video.subtitle.subtitlePositionForOffset
import com.android.bilix.app.feature.video.ui.components.PlayerSubtitleAppearance
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.ExoPlayer
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.subtitle.SUBTITLE_GAP_HOLD_MS
import com.android.bilix.app.feature.video.subtitle.SubtitleDisplayMode
import com.android.bilix.app.feature.video.subtitle.SubtitleTrackOption
import com.android.bilix.app.feature.video.subtitle.buildSubtitleTrackOptions
import com.android.bilix.app.feature.video.subtitle.isSubtitleFeatureEnabledForUser
import com.android.bilix.app.feature.video.subtitle.normalizeSubtitleDisplayMode
import com.android.bilix.app.feature.video.subtitle.normalizeSubtitleVerticalOffsetFraction
import com.android.bilix.app.feature.video.subtitle.resolveSubtitleControlAvailability
import com.android.bilix.app.feature.video.subtitle.resolveSubtitleInitialDisplayMode
import com.android.bilix.app.feature.video.subtitle.resolveSubtitleDisplayModePreservingManualChoice
import com.android.bilix.app.feature.video.subtitle.resolveSubtitleDisplayOptions
import com.android.bilix.app.feature.video.subtitle.resolveSubtitlePositionPollingIdentity
import com.android.bilix.app.feature.video.subtitle.resolveSubtitleDisplayTextAt
import com.android.bilix.app.feature.video.subtitle.resolveSubtitleTextSizeSpec
import com.android.bilix.app.feature.video.subtitle.resolveSubtitleTrackDisplayLabel
import com.android.bilix.app.feature.video.subtitle.shouldKeepSubtitleOverlayMounted
import com.android.bilix.app.feature.video.subtitle.shouldRenderPrimarySubtitle
import com.android.bilix.app.feature.video.subtitle.shouldRenderSecondarySubtitle
import com.android.bilix.app.feature.video.subtitle.SubtitleAutoPreference
import com.android.bilix.app.feature.video.ui.section.resolveSubtitleLanguageLabel
import com.android.bilix.app.feature.video.viewmodel.VideoPlaybackUiState
import kotlinx.coroutines.launch


/**
 * Bottom padding for portrait subtitle text relative to chrome visibility.
 * Controls strip + progress + home indicator need more clearance when chrome is up.
 */
internal fun resolvePortraitSubtitleBottomPaddingDp(
    controlsVisible: Boolean,
    commentExpansionProgress: Float = 0f
): Int {
    if (commentExpansionProgress > 0.35f) return 36
    return if (controlsVisible) 88 else 40
}

internal fun shouldShowPortraitSubtitleChip(
    featureEnabled: Boolean,
    trackAvailable: Boolean
): Boolean = featureEnabled && trackAvailable

internal fun resolvePortraitSubtitleBelongsToPage(
    success: VideoPlaybackUiState.Success?,
    pageBvid: String,
    pageCid: Long
): Boolean {
    if (success == null || pageCid <= 0L || pageBvid.isBlank()) return false
    return success.subtitleOwnerBvid == pageBvid &&
        success.subtitleOwnerCid == pageCid &&
        success.info.bvid == pageBvid &&
        success.info.cid == pageCid
}

@Composable
fun PortraitSubtitleHost(
    success: VideoPlaybackUiState.Success?,
    player: ExoPlayer,
    pageBvid: String,
    pageCid: Long,
    isCurrentPage: Boolean,
    controlsVisible: Boolean,
    commentExpansionProgress: Float,
    subtitleAutoPreference: SubtitleAutoPreference,
    /** 玩家在播放器里最后选择的字幕模式；null = 还没选过。 */
    subtitleRememberedMode: SubtitleDisplayMode? = null,
    isMuted: Boolean,
    onSubtitleTrackSelected: (String) -> Unit,
    onControlsChange: (SubtitleControlUiState, SubtitleControlCallbacks) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val featureEnabled = isSubtitleFeatureEnabledForUser()
    val belongsToPage = resolvePortraitSubtitleBelongsToPage(
        success = success,
        pageBvid = pageBvid,
        pageCid = pageCid
    )
    if (!featureEnabled || !isCurrentPage || success == null || !belongsToPage) {
        LaunchedEffect(featureEnabled, isCurrentPage, belongsToPage) {
            onControlsChange(SubtitleControlUiState(), SubtitleControlCallbacks())
        }
        return
    }

    val subtitleSession = remember(pageBvid, pageCid) { PiliSubtitleSessions.get(pageBvid, pageCid) }
    val subtitleContext = LocalContext.current
    val subtitleAppearance by remember(subtitleContext) {
        SubtitleToolsStore.appearance(subtitleContext)
    }.collectAsStateWithLifecycle(initialValue = PlayerSubtitleAppearance())
    val primaryTrackBound = !success.subtitlePrimaryTrackKey.isNullOrBlank() ||
        !success.subtitlePrimaryLanguage.isNullOrBlank()
    val secondaryTrackBound = !success.subtitleSecondaryTrackKey.isNullOrBlank() ||
        !success.subtitleSecondaryLanguage.isNullOrBlank()
    val primaryCueAvailable = success.subtitlePrimaryCues.isNotEmpty()
    val secondaryCueAvailable = success.subtitleSecondaryCues.isNotEmpty()
    val availability = resolveSubtitleControlAvailability(
        primaryTrackBound = primaryTrackBound,
        secondaryTrackBound = secondaryTrackBound,
        primaryCueAvailable = primaryCueAvailable,
        secondaryCueAvailable = secondaryCueAvailable
    )
    if (!availability.trackAvailable) {
        LaunchedEffect(availability.trackAvailable) {
            onControlsChange(SubtitleControlUiState(), SubtitleControlCallbacks())
        }
        return
    }

    val primaryLabel = success.subtitleTracks.firstOrNull {
        it.trackKey == success.subtitlePrimaryTrackKey
    }?.let(::resolveSubtitleTrackDisplayLabel)
        ?: resolveSubtitleLanguageLabel(
            languageCode = success.subtitlePrimaryLanguage,
            fallbackLabel = "中文"
        )
    val secondaryLabel = success.subtitleTracks.firstOrNull {
        it.trackKey == success.subtitleSecondaryTrackKey
    }?.let(::resolveSubtitleTrackDisplayLabel)
        ?: resolveSubtitleLanguageLabel(
            languageCode = success.subtitleSecondaryLanguage,
            fallbackLabel = "英文"
        )
    val trackOptions = buildSubtitleTrackOptions(
        tracks = success.subtitleTracks,
        selectedTrackKey = success.subtitlePrimaryTrackKey
    )

    val sessionKey = remember(
        pageBvid,
        pageCid,
        success.subtitlePrimaryLanguage,
        success.subtitleSecondaryLanguage,
        success.subtitlePrimaryLikelyAi,
        success.subtitleSecondaryLikelyAi,
        subtitleAutoPreference,
        subtitleRememberedMode
    ) {
        "${pageBvid}_${pageCid}_${success.subtitlePrimaryLanguage}_${success.subtitleSecondaryLanguage}_" +
            "${success.subtitlePrimaryLikelyAi}_${success.subtitleSecondaryLikelyAi}_${subtitleAutoPreference.name}_${subtitleRememberedMode?.name ?: "none"}"
    }
    // 玩家在竖屏手动选过字幕模式：本次播放内以手动选择为准，
    // 档位或记忆值回流都不再把它顶回去（与横屏的手动覆盖一致）。
    var subtitleManuallyChanged by rememberSaveable(pageBvid, pageCid) {
        mutableStateOf(false)
    }
    var displayModePreference by rememberSaveable(pageBvid, pageCid) {
        mutableStateOf(
            resolveSubtitleInitialDisplayMode(
                rememberedMode = subtitleRememberedMode,
                preference = subtitleAutoPreference,
                hasPrimaryTrack = availability.primarySelectable,
                hasSecondaryTrack = availability.secondarySelectable,
                primaryTrackLikelyAi = success.subtitlePrimaryLikelyAi,
                secondaryTrackLikelyAi = success.subtitleSecondaryLikelyAi,
                isMuted = isMuted,
                primaryTrackLanguage = success.subtitlePrimaryLanguage,
                secondaryTrackLanguage = success.subtitleSecondaryLanguage
            )
        )
    }
    // 档位、记忆值、字幕轨道都是异步读到的：会话键变了就重算一次初始模式，
    // 否则竖屏会一直用「还没读到」时算出的初值；玩家手动改过就不重算。
    // 会话键与横屏同一口径（轨道语言、AI 标记、档位、记忆值都算在内）。
    LaunchedEffect(sessionKey, subtitleManuallyChanged) {
        displayModePreference = resolveSubtitleDisplayModePreservingManualChoice(
            currentMode = displayModePreference,
            policyMode = resolveSubtitleInitialDisplayMode(
                rememberedMode = subtitleRememberedMode,
                preference = subtitleAutoPreference,
                hasPrimaryTrack = availability.primarySelectable,
                hasSecondaryTrack = availability.secondarySelectable,
                primaryTrackLikelyAi = success.subtitlePrimaryLikelyAi,
                secondaryTrackLikelyAi = success.subtitleSecondaryLikelyAi,
                isMuted = isMuted,
                primaryTrackLanguage = success.subtitlePrimaryLanguage,
                secondaryTrackLanguage = success.subtitleSecondaryLanguage
            ),
            manuallyChanged = subtitleManuallyChanged,
        )
    }
    var largeTextEnabled by rememberSaveable(pageBvid, pageCid) {
        mutableStateOf(false)
    }

    val displayMode = normalizeSubtitleDisplayMode(
        preferredMode = displayModePreference,
        hasPrimaryTrack = primaryCueAvailable || primaryTrackBound,
        hasSecondaryTrack = secondaryCueAvailable || secondaryTrackBound
    )
    val overlayEnabled = displayMode != SubtitleDisplayMode.OFF
    val configuration = LocalConfiguration.current
    val textSizeSpec = remember(configuration.screenWidthDp, largeTextEnabled) {
        resolveSubtitleTextSizeSpec(
            playerWidthDp = configuration.screenWidthDp,
            largeTextEnabled = largeTextEnabled
        )
    }

    val pollingIdentity = resolveSubtitlePositionPollingIdentity(
        bvid = pageBvid,
        cid = pageCid
    )
    val subtitleTimeline = remember(success.subtitlePrimaryCues, success.subtitleSecondaryCues, subtitleSession.timeOffsetMs) {
        com.android.bilix.app.feature.video.subtitle.subtitlePositionTimeline(
            success.subtitlePrimaryCues, success.subtitleSecondaryCues, subtitleSession.timeOffsetMs,
            endHoldMs = SUBTITLE_GAP_HOLD_MS,
        )
    }
    val positionState = com.android.bilix.app.core.player.rememberPlaybackPosition(
        player = player,
        identity = pollingIdentity,
        enabled = overlayEnabled && subtitleSession.selectedTrackKey == null &&
            (primaryCueAvailable || secondaryCueAvailable),
        timeline = subtitleTimeline,
    )
    val (primaryTextState, secondaryTextState) =
        com.android.bilix.app.feature.video.subtitle.rememberSubtitleLineStates(
            positionState = positionState,
            primaryCues = success.subtitlePrimaryCues,
            secondaryCues = success.subtitleSecondaryCues,
            displayMode = displayMode,
            timeOffsetMs = subtitleSession.timeOffsetMs,
        )

    val keepMounted = shouldKeepSubtitleOverlayMounted(
        overlayEnabled = overlayEnabled,
        isInPipMode = false,
        isAudioOnly = false,
        suppressOverlay = false
    )
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val storedPortraitOffset by SettingsManager
        .getSubtitlePortraitVerticalOffsetFraction(context)
        .collectAsStateWithLifecycle(initialValue = 0f)
    val subtitlePositionLocked by SettingsManager
        .getSubtitlePositionLocked(context)
        .collectAsStateWithLifecycle(initialValue = true)
    val bottomPaddingDp = resolvePortraitSubtitleBottomPaddingDp(
        controlsVisible = controlsVisible && !subtitlePositionLocked,
        commentExpansionProgress = commentExpansionProgress
    )
    var subtitleVerticalOffsetFraction by rememberSaveable(pageBvid) {
        mutableFloatStateOf(storedPortraitOffset)
    }
    var isDraggingSubtitleOffset by remember { mutableStateOf(false) }
    LaunchedEffect(storedPortraitOffset, pageBvid) {
        if (!isDraggingSubtitleOffset) {
            subtitleVerticalOffsetFraction = storedPortraitOffset
        }
    }
    val controlState = SubtitleControlUiState(
        trackAvailable = availability.trackAvailable,
        primaryAvailable = availability.primarySelectable,
        secondaryAvailable = availability.secondarySelectable,
        enabled = overlayEnabled,
        displayMode = displayMode,
        primaryLabel = primaryLabel,
        secondaryLabel = secondaryLabel,
        trackOptions = trackOptions,
        largeTextEnabled = largeTextEnabled,
        positionLocked = subtitlePositionLocked,
    )
    val currentTrackSelected = rememberUpdatedState(onSubtitleTrackSelected)
    val controlCallbacks = remember(sessionKey, context, scope) {
        SubtitleControlCallbacks(
            onDisplayModeChange = { mode ->
                displayModePreference = mode
                subtitleManuallyChanged = true
                // 玩家手动选过的字幕模式要记住，下次进视频按它起字幕。
                scope.launch { SettingsManager.setSubtitleDisplayModePreference(context, mode) }
            },
            onEnabledChange = { enabled ->
                val mode = if (enabled) SubtitleDisplayMode.PRIMARY_ONLY else SubtitleDisplayMode.OFF
                displayModePreference = mode
                subtitleManuallyChanged = true
                scope.launch { SettingsManager.setSubtitleDisplayModePreference(context, mode) }
            },
            onTrackSelected = {
                currentTrackSelected.value(it)
                displayModePreference = SubtitleDisplayMode.PRIMARY_ONLY
                subtitleManuallyChanged = true
                scope.launch {
                    SettingsManager.setSubtitleDisplayModePreference(
                        context,
                        SubtitleDisplayMode.PRIMARY_ONLY,
                    )
                }
            },
            onLargeTextChange = { largeTextEnabled = it },
            onPositionLockedChange = { locked ->
                scope.launch { SettingsManager.setSubtitlePositionLocked(context, locked) }
            },
        )
    }
    LaunchedEffect(controlState, controlCallbacks) {
        onControlsChange(controlState, controlCallbacks)
    }

    // 未自定义字幕时保留玻璃原有排版；自定义样式与原生路径共用渲染器。
    val glassLayout = com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled &&
        subtitleAppearance == PlayerSubtitleAppearance()
    Box(modifier = modifier.fillMaxSize()) {
        if (keepMounted && subtitleSession.selectedTrackKey == null) {
            val isTopPlacement = subtitleAppearance.placement ==
                com.android.bilix.app.feature.video.ui.components.SubtitlePlacement.TOP
            Column(
                modifier = Modifier
                    .align(if (isTopPlacement) Alignment.TopCenter else Alignment.BottomCenter)
                    .offset {
                        IntOffset(
                            x = 0,
                            y = with(density) {
                                (configuration.screenHeightDp * subtitleVerticalOffsetFraction)
                                    .dp
                                    .roundToPx()
                            }
                        )
                    }
                    .then(
                        if (glassLayout) Modifier
                            .fillMaxWidth(0.92f)
                            .padding(horizontal = 12.dp)
                            .then(
                                if (isTopPlacement) Modifier.statusBarsPadding().padding(top = subtitleAppearance.bottomPadding.dp)
                                else Modifier.padding(bottom = bottomPaddingDp.dp)
                            )
                            .padding(vertical = 6.dp)
                        else Modifier
                            .fillMaxWidth()
                            .padding(horizontal = subtitleAppearance.horizontalPadding.dp)
                            .then(
                                if (isTopPlacement) Modifier.statusBarsPadding().padding(top = subtitleAppearance.bottomPadding.dp)
                                else Modifier.padding(bottom = (bottomPaddingDp + subtitleAppearance.bottomPadding).dp)
                            )
                    )
                    .then(
                        if (subtitlePositionLocked) {
                            Modifier
                        } else {
                            Modifier.pointerInput(configuration.screenHeightDp) {
                                detectDragGestures(
                                    onDragStart = { isDraggingSubtitleOffset = true },
                                    onDragEnd = {
                                        isDraggingSubtitleOffset = false
                                        scope.launch {
                                            SettingsManager.setSubtitlePortraitVerticalOffsetFraction(
                                                context,
                                                subtitleVerticalOffsetFraction
                                            )
                                        }
                                    },
                                    onDragCancel = { isDraggingSubtitleOffset = false },
                                    onDrag = { change, dragAmount ->
                                        val screenHeightPx = with(density) {
                                            configuration.screenHeightDp.dp.toPx()
                                        }.coerceAtLeast(1f)
                                        subtitleVerticalOffsetFraction =
                                            normalizeSubtitleVerticalOffsetFraction(
                                                subtitleVerticalOffsetFraction +
                                                    dragAmount.y / screenHeightPx
                                            )
                                        change.consume()
                                    }
                                )
                            }
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                com.android.bilix.app.feature.video.subtitle.PiliDualSubtitleLines(
                    primaryTextProvider = { primaryTextState.value },
                    secondaryTextProvider = { secondaryTextState.value },
                    appearance = subtitleAppearance,
                    primaryTextSizeSp = textSizeSpec.primarySp,
                    secondaryTextSizeSp = textSizeSpec.secondarySp,
                    isFullscreen = false,
                )
            }
        }

    }
}

