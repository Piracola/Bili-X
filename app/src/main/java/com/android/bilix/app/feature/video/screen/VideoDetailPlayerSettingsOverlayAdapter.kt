package com.android.bilix.app.feature.video.screen

import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.ui.AppAlertDialog
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.AppTextButton
import com.android.bilix.app.feature.video.danmaku.DanmakuManager
import com.android.bilix.app.feature.video.ui.section.resolveVideoPlayerDanmakuSettingsScope
import com.android.bilix.app.feature.video.ui.section.LocalUseTabletDanmakuStyle
import com.android.bilix.app.feature.video.viewmodel.VideoPlaybackViewModel

@Composable
internal fun VideoDetailPlayerSettingsOverlayAdapter(
    context: Context,
    viewModel: VideoPlaybackViewModel,
    isFullscreenMode: Boolean,
    isPortraitFullscreen: Boolean,
    danmakuManager: DanmakuManager,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // 初始画质没能拿到时的一次性说明；只保留说明，不含已删除的画质切换失败开关。
    val initialQualityNotice by viewModel.initialQualityNotice.collectAsStateWithLifecycle()
    initialQualityNotice?.let { notice ->
        AppAlertDialog(
            onDismissRequest = { viewModel.dismissInitialQualityNotice() },
            title = { AppText(notice.title) },
            text = { AppText(notice.message) },
            confirmButton = {
                AppTextButton(onClick = { viewModel.dismissInitialQualityNotice() }) {
                    AppText("知道了")
                }
            },
        )
    }
    val useTabletDanmakuStyle = LocalUseTabletDanmakuStyle.current
    val activeDanmakuScope = remember(isFullscreenMode, isPortraitFullscreen, useTabletDanmakuStyle) {
        resolveVideoPlayerDanmakuSettingsScope(
            isFullscreen = isFullscreenMode,
            isPortraitFullscreen = isPortraitFullscreen,
            useTabletLayout = useTabletDanmakuStyle,
        )
    }
    val activeDanmakuBlockRulesRaw by remember(context, activeDanmakuScope) {
        SettingsManager.getDanmakuBlockRulesRaw(context, activeDanmakuScope)
    }.collectAsStateWithLifecycle(initialValue = "", lifecycle = lifecycle)
    val danmakuPreferenceScope = rememberCoroutineScope()

    VideoDetailDanmakuContextMenu(
        context = context,
        viewModel = viewModel,
        activeDanmakuBlockRulesRaw = activeDanmakuBlockRulesRaw,
        activeDanmakuScope = activeDanmakuScope,
        sortPreferenceScope = danmakuPreferenceScope,
    )

    val selectedDanmakuMenu by viewModel.danmakuMenuState.collectAsStateWithLifecycle()
    LaunchedEffect(danmakuManager, selectedDanmakuMenu.visible) {
        if (!selectedDanmakuMenu.visible) danmakuManager.clearTapSelection()
    }
    LaunchedEffect(danmakuManager, selectedDanmakuMenu, danmakuManager.isTapSelectionActive, danmakuManager.tapInteractionEnabled) {
        if (selectedDanmakuMenu.visible &&
            selectedDanmakuMenu.tapAnchor?.owner === danmakuManager.tapSelectionOwner
        ) {
            if (!danmakuManager.tapInteractionEnabled) viewModel.hideDanmakuMenu()
            else if (selectedDanmakuMenu.expandedActions) danmakuManager.clearTapSelection()
            else if (!danmakuManager.isTapSelectionActive) viewModel.hideDanmakuMenu()
        }
    }
    DisposableEffect(danmakuManager, isFullscreenMode, isPortraitFullscreen) {
        onDispose {
            danmakuManager.clearTapSelection()
            viewModel.hideDanmakuMenu()
        }
    }
    DisposableEffect(danmakuManager, viewModel) {
        danmakuManager.setOnDanmakuClickListener { text, dmid, userHash, isSelf, anchor ->
            android.util.Log.d("VideoDetailScreen", "👆 Danmaku clicked: $text")
            viewModel.showDanmakuMenu(dmid, text, userHash, isSelf, anchor)
        }
        onDispose { danmakuManager.setOnDanmakuClickListener(null) }
    }
}
