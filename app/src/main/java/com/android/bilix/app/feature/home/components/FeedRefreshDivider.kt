package com.android.bilix.app.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.AppSpacingTokens
import com.android.bilix.app.core.ui.AppSurfaceTokens
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.ui.components.AppSurface
import com.android.bilix.app.core.ui.components.AppText

@Composable
internal fun FeedRefreshDivider(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val shape = AppShapes.resolveContainerShape(ContainerLevel.Card, liquidGlassEnabled = false)
    val containerColor = AppSurfaceTokens.surfaceContainerHigh()
    val titleColor = AppContentColors.primaryText()
    val summaryColor = AppContentColors.secondaryText()
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacingTokens.Medium, vertical = AppSpacingTokens.Small),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppText(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            AppText(
                text = summary,
                color = summaryColor,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
    if (onClick != null) {
        AppSurface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = titleColor,
            content = content,
        )
    } else {
        AppSurface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = titleColor,
            content = content,
        )
    }
}
