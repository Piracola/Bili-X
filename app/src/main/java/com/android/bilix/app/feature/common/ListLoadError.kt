package com.android.bilix.app.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.AppSpacingTokens
import com.android.bilix.app.core.ui.components.AppButton
import com.android.bilix.app.core.ui.components.AppText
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

/** 详情页整页加载失败：提示与重试按钮居中，外部 padding 由调用方通过 [modifier] 传入。 */
@Composable
internal fun DetailLoadError(
    message: String,
    retryLabel: String,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacingTokens.Medium),
        ) {
            AppText(
                text = message,
                color = AppContentColors.secondaryText(),
            )
            AppButton(onClick = onRetry) {
                AppText(retryLabel)
            }
        }
    }
}
