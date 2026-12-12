package com.android.bilix.app.core.ui.renderer.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.ui.components.appDesktopFocusableItemVisuals
import com.android.bilix.app.core.ui.components.appSwitchThumbColor
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.SwitchDefaults

@Composable
internal fun AppMiuixSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
) {
    ProvideAppMiuixHapticFeedback {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            // 圆钮按明暗主题固定，轨道与文字颜色沿用原生默认。
            colors = SwitchDefaults.switchColors(
                checkedThumbColor = appSwitchThumbColor(),
                uncheckedThumbColor = appSwitchThumbColor(),
            ),
            modifier = modifier.appDesktopFocusableItemVisuals(enabled && onCheckedChange != null),
        )
    }
}
