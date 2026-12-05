package com.android.bilix.app.core.ui.renderer.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.ui.components.appDesktopFocusableItemVisuals
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.RadioButtonDefaults

@Composable
internal fun AppMiuixRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
) {
    ProvideAppMiuixHapticFeedback(scene = com.android.bilix.app.core.ui.AppHapticScene.MENUS) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            modifier = modifier.appDesktopFocusableItemVisuals(enabled && onClick != null),
            enabled = enabled,
            colors = RadioButtonDefaults.radioButtonColors(),
        )
    }
}
