package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.rounded.GridView
import com.android.bilix.app.core.ui.icons.rounded.CollectionsBookmark
import com.android.bilix.app.core.ui.icons.rounded.Home
import com.android.bilix.app.core.ui.icons.rounded.LiveTv
import com.android.bilix.app.core.ui.icons.rounded.Memory
import com.android.bilix.app.core.ui.icons.rounded.People
import com.android.bilix.app.core.ui.icons.rounded.School
import com.android.bilix.app.core.ui.icons.rounded.SportsEsports
import com.android.bilix.app.core.ui.icons.rounded.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import com.android.bilix.app.feature.home.HomeCategory

/**
 * 顶部栏目固定使用 Material Rounded 图标。
 *
 * 顶部 Tab 通过紧凑的圆角选中背景表达状态，因此图标本身不随选中状态切换填充版本。
 * 底部导航仍使用独立的 Miuix 图标策略。
 */
internal fun resolveTopTabMaterialIcon(categoryKey: String): ImageVector {
    val normalizedKey = categoryKey.trim()
    val category = HomeCategory.entries.firstOrNull { entry ->
        entry.name.equals(normalizedKey, ignoreCase = true) || entry.label == normalizedKey
    }

    return when (category) {
        HomeCategory.RECOMMEND -> Icons.Rounded.Home
        HomeCategory.FOLLOW -> Icons.Rounded.People
        HomeCategory.POPULAR -> Icons.Rounded.Whatshot
        HomeCategory.ANIME -> Icons.Rounded.CollectionsBookmark
        HomeCategory.LIVE -> Icons.Rounded.LiveTv
        HomeCategory.GAME -> Icons.Rounded.SportsEsports
        HomeCategory.KNOWLEDGE -> Icons.Rounded.School
        HomeCategory.TECH -> Icons.Rounded.Memory
        null -> Icons.Rounded.GridView
    }
}
