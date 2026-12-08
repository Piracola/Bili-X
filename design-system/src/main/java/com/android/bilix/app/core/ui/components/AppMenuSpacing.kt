package com.android.bilix.app.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 展开式选项菜单的密度规格：手机端紧凑，大屏（平板 / 折叠屏展开）更松。
 * 统一组件里所有菜单都从这里取间距，不再各自写 8 / 12 字面量。
 */
data class AppMenuSpacing(
    /** 菜单内容四周的内边距。 */
    val panelInset: Dp,
    /** 单个条目左右内边距。 */
    val itemHorizontal: Dp,
    /** 单个条目上下内边距。 */
    val itemVertical: Dp,
    /** 单个条目最小高度（保证点击区域，不靠内边距硬撑）。 */
    val itemMinHeight: Dp,
    /** 条目标题与说明之间的小间距。 */
    val titleSubtitleGap: Dp,
    /** 相邻条目之间的间距；0 表示条目紧贴，只靠条目内边距分隔。 */
    val itemGap: Dp,
)

/** 大屏判定阈值：600dp 以上按平板档取值（Android 通用的 tablet 断点）。 */
const val APP_MENU_LARGE_SCREEN_MIN_WIDTH_DP = 600

/** 手机档：尽量压缩文字与文字之间、行与行之间的间距，做到紧凑精致。 */
val AppMenuSpacingCompact = AppMenuSpacing(
    panelInset = 6.dp,
    itemHorizontal = 12.dp,
    itemVertical = 6.dp,
    itemMinHeight = 36.dp,
    titleSubtitleGap = 2.dp,
    itemGap = 0.dp,
)

/** 大屏档：同样的结构，间距与最小高度各放宽一档，便于触控与阅读。 */
val AppMenuSpacingLarge = AppMenuSpacing(
    panelInset = 10.dp,
    itemHorizontal = 16.dp,
    itemVertical = 12.dp,
    itemMinHeight = 44.dp,
    titleSubtitleGap = 4.dp,
    itemGap = 2.dp,
)

@Composable
fun rememberAppMenuSpacing(): AppMenuSpacing {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val large = screenWidthDp >= APP_MENU_LARGE_SCREEN_MIN_WIDTH_DP
    return remember(large) { if (large) AppMenuSpacingLarge else AppMenuSpacingCompact }
}
