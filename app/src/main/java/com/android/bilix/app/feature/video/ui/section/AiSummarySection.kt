package com.android.bilix.app.feature.video.ui.section

import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppText

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.AdaptiveLoadingIndicator
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.ui.components.AppContentCard
import com.android.bilix.app.core.ui.components.AppSurface
import com.android.bilix.app.core.ui.components.AppTextButton
import com.android.bilix.app.feature.video.ui.VideoDetailShapes
import com.android.bilix.app.feature.video.viewmodel.AiSummaryPromptState
import com.android.bilix.app.feature.video.viewmodel.AiSummaryPromptTone
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.filled.*
import com.android.bilix.app.core.ui.icons.outlined.*

@Composable
fun AiSummaryPromptCard(
    promptState: AiSummaryPromptState,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val containerColor = when (promptState.tone) {
        AiSummaryPromptTone.INFO -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        AiSummaryPromptTone.MUTED -> MaterialTheme.colorScheme.surfaceContainerLow
        AiSummaryPromptTone.WARNING -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    }
    val accentColor = when (promptState.tone) {
        AiSummaryPromptTone.INFO -> AppContentColors.accent()
        AiSummaryPromptTone.MUTED -> AppContentColors.secondaryText()
        AiSummaryPromptTone.WARNING -> AppContentColors.error()
    }

    AppContentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        containerColor = containerColor,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LeadingIconBadge(containerColor = accentColor.copy(alpha = 0.12f)) {
                if (promptState.tone == AiSummaryPromptTone.INFO) {
                    AdaptiveLoadingIndicator(
                        size = 16.dp,
                        strokeWidth = 2.dp,
                        color = accentColor,
                    )
                } else {
                    AppIcon(
                        imageVector = if (promptState.tone == AiSummaryPromptTone.WARNING) {
                            Icons.Outlined.ErrorOutline
                        } else {
                            Icons.Outlined.Info
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = promptState.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AppContentColors.primaryText(),
                )
                Spacer(modifier = Modifier.height(2.dp))
                AppText(
                    text = promptState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText(),
                )
            }
        }

        if (!promptState.actionLabel.isNullOrBlank() && onActionClick != null) {
            Spacer(modifier = Modifier.height(8.dp))
            AppTextButton(
                onClick = onActionClick,
                modifier = Modifier.align(Alignment.End),
            ) {
                AppText(promptState.actionLabel)
            }
        }
    }
}

@Composable
private fun LeadingIconBadge(
    containerColor: Color,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(VideoDetailShapes.leadingIcon())
            .background(containerColor),
        contentAlignment = Alignment.Center,
        content = { content() },
    )
}

/** 主条目圆点 + 间距；子条目与标题列左缘对齐。 */
internal val OutlineBulletSlotWidth = 18.dp
/**
 * 时间戳列固定宽。芯片必须 [fillMaxWidth]，否则比例数字会让时钟图标左右参差
 * （右缘对齐时左缘仍不齐）。
 */
internal val OutlineTimestampColumnWidth = 76.dp

@Composable
private fun OutlineItemRow(
    title: String,
    timestamp: Long,
    isSubItem: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // 固定前导槽：主条目标圆点，子条目留白，标题列左缘一致。
        Box(
            modifier = Modifier
                .width(OutlineBulletSlotWidth)
                .padding(top = 6.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            if (!isSubItem) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(AppContentColors.accent()),
                )
            }
        }

        AppText(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = AppContentColors.primaryText(),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )

        // 固定列宽 + 满宽芯片 + 表内居中，时钟图标与 mm:ss 形成垂直列。
        Box(
            modifier = Modifier
                .width(OutlineTimestampColumnWidth)
                .padding(top = 2.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            AppSurface(
                color = AppContentColors.accent().copy(alpha = 0.1f),
                shape = AppShapes.container(ContainerLevel.Tag),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    AppIcon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = AppContentColors.accent(),
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    AppText(
                        text = formatAiSummaryTimestamp(timestamp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = AppContentColors.accent(),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** mm:ss，秒级时间点；使用等宽数字特性减少视觉漂移。 */
internal fun formatAiSummaryTimestamp(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val m = safe / 60
    val s = safe % 60
    return "%02d:%02d".format(m, s)
}
