package com.android.bilix.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/** Typography roles shared by feed cards regardless of their visual composition. */
data class FeedContentTypography(
    val title: TextStyle,
    val author: TextStyle,
    val statistic: TextStyle,
    val coverBadge: TextStyle,
)

enum class FeedTitleHierarchy {
    Compact,
    Standard,
    Prominent,
}

@Composable
fun feedContentTypography(
    titleHierarchy: FeedTitleHierarchy = FeedTitleHierarchy.Compact,
): FeedContentTypography {
    val bodyMedium = MaterialTheme.typography.bodyMedium
    val author = MaterialTheme.typography.labelMedium
    // 行高倍数、字重与 tabular 数字等规则在 design-tokens 的 FeedContentTextRoles 唯一维护，
    // TV 卡片用 tv-material 字阶装配同一规则；此处只保留手机 Material 字阶。
    // 2026-12-07 字号对齐：统计/角标两套主题统一 labelSmall，不再按主题分档。
    val statisticBase = MaterialTheme.typography.labelSmall
    val badgeBase = MaterialTheme.typography.labelSmall
    return FeedContentTypography(
        title = when (titleHierarchy) {
            FeedTitleHierarchy.Compact -> FeedContentTextRoles.titleCompact(bodyMedium)
            FeedTitleHierarchy.Standard -> FeedContentTextRoles.titleStandard(bodyMedium)
            FeedTitleHierarchy.Prominent -> FeedContentTextRoles.titleProminent(bodyMedium)
        },
        author = FeedContentTextRoles.author(author),
        statistic = FeedContentTextRoles.statistic(statisticBase),
        coverBadge = FeedContentTextRoles.coverBadge(badgeBase),
    )
}
