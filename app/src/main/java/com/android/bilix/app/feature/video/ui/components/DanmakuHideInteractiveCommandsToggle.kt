package com.android.bilix.app.feature.video.ui.components

import android.content.Context
import com.android.bilix.app.core.store.SettingsManager

/**
 * 「视频内互动提示」开关的方向约定与落库通道。
 *
 * 开关显示的是「互动提示是否显示」，存储的是「是否隐藏互动提示」，两者方向相反。
 * 面板自己落库并回传宿主，回传值与落库值必须是同一个，
 * 否则播放器的本地状态和存储会各说各话。
 */

/** 开关拨到某个状态后，存储里该写入的「隐藏互动提示」值。 */
internal fun danmakuHideValueForToggle(toggleChecked: Boolean): Boolean = !toggleChecked

/** 存储里的「隐藏互动提示」值，换算成开关应该显示的状态。 */
internal fun danmakuToggleCheckedForHideValue(hideInteractiveCommands: Boolean): Boolean = !hideInteractiveCommands

/**
 * 拨动开关后落库并回传宿主：两处用同一个值。
 */
internal suspend fun applyDanmakuHideInteractiveCommandsToggle(
    context: Context,
    toggleChecked: Boolean,
    onHostValue: (Boolean) -> Unit,
) {
    val hideValue = danmakuHideValueForToggle(toggleChecked)
    onHostValue(hideValue)
    SettingsManager.setDanmakuHideInteractiveCommands(context, hideValue)
}
