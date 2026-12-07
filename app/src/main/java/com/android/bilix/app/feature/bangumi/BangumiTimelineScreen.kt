// 文件路径: feature/bangumi/BangumiTimelineScreen.kt
package com.android.bilix.app.feature.bangumi

import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.components.AppText

import androidx.compose.foundation.layout.*
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.ui.components.AppFilterChip
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
//  已改用 AppContentColors.accent()
import com.android.bilix.app.data.model.response.TimelineDay

@Composable
private fun DayChip(
    day: TimelineDay,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isToday = day.isToday == 1
    val weekDays = listOf("", "周一", "周二", "周三", "周四", "周五", "周六", "周日")
    val weekDay = weekDays.getOrElse(day.dayOfWeek) { "" }

    // 解析日期获取月日
    val dateParts = day.date.split("-")
    val displayDate = if (dateParts.size >= 3) {
        "${dateParts[1].toIntOrNull() ?: 0}/${dateParts[2].toIntOrNull() ?: 0}"
    } else {
        day.date
    }

    AppFilterChip(
        selected = isSelected,
        onClick = onClick,
        shape = AppShapes.container(ContainerLevel.Card),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = if (isToday) {
                AppContentColors.accent().copy(alpha = 0.2f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            },
            labelColor = if (isToday) {
                AppContentColors.accent()
            } else {
                AppContentColors.primaryText()
            },
            selectedContainerColor = AppContentColors.accent(),
            selectedLabelColor = AppContentColors.onAccent(),
        ),
        border = null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        label = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AppText(
                    text = if (isToday) "今天" else weekDay,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isSelected -> AppContentColors.onAccent()
                        isToday -> AppContentColors.accent()
                        else -> AppContentColors.primaryText()
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                AppText(
                    text = displayDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isSelected -> AppContentColors.onAccent().copy(alpha = 0.8f)
                        isToday -> AppContentColors.accent().copy(alpha = 0.7f)
                        else -> AppContentColors.secondaryText()
                    }
                )
            }
        },
    )
}
