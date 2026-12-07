// 文件路径: feature/bangumi/ui/list/BangumiListComponents.kt
package com.android.bilix.app.feature.bangumi.ui.list

import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.components.AppText

import androidx.compose.foundation.layout.*
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.components.AppSurface
import com.android.bilix.app.feature.bangumi.resolveBangumiCoverBadgeColors

/**
 * 番剧角标组件
 */
@Composable
fun BangumiBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = AppContentColors.accent()
) {
    val brandColors = when (text.trim()) {
        "限免", "免费" -> com.android.bilix.app.feature.bangumi.bangumiBrandBadgeColors(text)
        "预告" -> com.android.bilix.app.core.theme.AdaptiveAccentColors(Color.Black.copy(alpha = 0.54f), Color.White)
        else -> null
    }
    val colorScheme = MaterialTheme.colorScheme
    val badgeColors = remember(
        containerColor,
        colorScheme.onPrimary,
        colorScheme.surface,
        colorScheme.onSurface,
    ) {
        resolveBangumiCoverBadgeColors(
            primary = containerColor,
            onPrimary = colorScheme.onPrimary,
            surface = colorScheme.surface,
            onSurface = colorScheme.onSurface,
        )
    }
    AppSurface(
        modifier = modifier,
        color = brandColors?.backgroundColor ?: badgeColors.containerColor,
        shape = AppShapes.container(ContainerLevel.Tag)
    ) {
        AppText(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            color = brandColors?.contentColor ?: badgeColors.contentColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
