package com.android.bilix.app.feature.video.ui.components

import android.content.Context
import com.android.bilix.app.core.store.SettingsManager

/**
 * 「视频内互动提示」开关的落库通道。
 *
 * 开关显示的是「视频内互动提示是否显示」，存储的是「是否隐藏互动提示」，两者方向相反。
 * 面板自己持有这份状态并直接落库，不再只依赖宿主回调：
 * 竖屏详情页播放器这条链没有把宿主的互动提示回调接进来，开关会变成哑开关。
 */
internal class DanmakuHideInteractiveCommandsToggle(
    private val context: Context,
) {
    /** 开关切换后要写入存储的「隐藏互动提示」值。 */
    fun resolveHideValue(toggleChecked: Boolean): Boolean = !toggleChecked

    /** 开关当前是否显示为开启（true = 显示视频内互动提示）。 */
    fun resolveChecked(hideInteractiveCommands: Boolean): Boolean = !hideInteractiveCommands

    /** 拨动开关后直接落库，保证没有宿主回调时也能生效。 */
    suspend fun persist(toggleChecked: Boolean) {
        SettingsManager.setDanmakuHideInteractiveCommands(context, resolveHideValue(toggleChecked))
    }
}
