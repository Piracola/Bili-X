package com.android.bilix.app.core.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.ui.renderer.miuix.AppMiuixSwitch

@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    showThumbIcon: Boolean = true,
) {
    // Miuix and the glass switch retain their own toggle/drag feedback.
    AppExactTouchTargets {
        if (useAppLiquidValueControls()) {
            AppLiquidSwitch(
                checked, onCheckedChange, modifier, enabled, thumbContent, interactionSource,
            )
        } else {
            AppMiuixSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
    }
}
