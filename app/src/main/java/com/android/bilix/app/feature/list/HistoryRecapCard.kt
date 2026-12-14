package com.android.bilix.app.feature.list

internal fun formatRecapDuration(totalSec: Long): String {
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    return when {
        hours > 0 -> "约 $hours 小时"
        minutes > 0 -> "约 $minutes 分钟"
        totalSec > 0 -> "不足 1 分钟"
        else -> ""
    }
}
