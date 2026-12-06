package com.android.bilix.app.feature.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.popup.AppGlassPopupHost
import com.android.bilix.app.feature.home.components.resolveLiquidGlassTuning

/** 设置页保留独立底栏避让；材质与手势由公共同窗宿主提供。 */
@Composable
internal fun SettingsGlassChoicePopupHost(
    glassAvailable: Boolean,
    bottomInset: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    if (!glassAvailable) {
        content()
        return
    }
    AppGlassPopupHost(
        glassAvailable = true,
        tuning = resolveLiquidGlassTuning(),
        bottomInset = bottomInset,
        content = content,
    )
}
