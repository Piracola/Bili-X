package com.android.bilix.app.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.NumberPicker

/** The caller owns the pending value; selecting a number never commits a timer. */
@Composable
fun AppNumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 0..59,
    label: String = "分钟",
) {
    Column(modifier = modifier) {
        AppText(label)
        com.android.bilix.app.core.ui.ProvideAppHapticScene(com.android.bilix.app.core.ui.AppHapticScene.ADJUSTMENT) {
            NumberPicker(
                value = value.coerceIn(range),
                onValueChange = onValueChange,
                range = range,
                visibleItemCount = 3,
                wrapAround = false,
                modifier = Modifier.heightIn(min = 135.dp),
            )
        }
    }
}
