package com.android.bilix.app.feature.settings

import android.content.Context
import com.android.bilix.app.core.push.PushConfigStore
import com.android.bilix.app.core.store.SettingsManager

/**
 * 关闭开发者选项时同步收口只能从开发者入口开启的能力，
 * 避免入口隐藏后功能仍在运行、用户又无处关闭。
 */
internal suspend fun disableDeveloperMode(context: Context) {
    SettingsManager.setDeveloperModeEnabled(context, false)
    // 允许明文调试的开关随入口一起消失，必须同时复位为安全默认。
    PushConfigStore.setAllowPlaintext(context, false)
}
