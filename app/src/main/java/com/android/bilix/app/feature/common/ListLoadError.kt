package com.android.bilix.app.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.ui.components.AppContentStateAction
import com.android.bilix.app.core.ui.components.AppContentStatePresentation
import com.android.bilix.app.core.ui.components.AppErrorState

@Composable
internal fun ListLoadError(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
) {
    AppErrorState(
        title = message,
        modifier = modifier,
        presentation = AppContentStatePresentation.INLINE,
        showIcon = false,
        secondaryAction = AppContentStateAction("重试", onRetry),
    )
}
