package com.android.bilix.app.feature.home.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.android.bilix.app.R
import com.android.bilix.app.core.ui.icons.miuix.MiuixIcons
import com.android.bilix.app.core.ui.icons.miuix.extended.Community
import com.android.bilix.app.core.ui.icons.miuix.extended.Contacts
import com.android.bilix.app.core.ui.icons.miuix.extended.ContactsCircle
import com.android.bilix.app.core.ui.icons.miuix.extended.Favorites
import com.android.bilix.app.core.ui.icons.miuix.extended.Folder
import com.android.bilix.app.core.ui.icons.miuix.extended.GridView
import com.android.bilix.app.core.ui.icons.miuix.extended.Music
import com.android.bilix.app.core.ui.icons.miuix.extended.Notes
import com.android.bilix.app.core.ui.icons.miuix.extended.Play
import com.android.bilix.app.core.ui.icons.miuix.extended.Recording
import com.android.bilix.app.core.ui.icons.miuix.extended.Settings
import com.android.bilix.app.core.ui.icons.miuix.extended.Stopwatch
import com.android.bilix.app.core.ui.icons.miuix.extended.Store
import com.android.bilix.app.core.ui.icons.miuix.extended.Tasks
import com.android.bilix.app.core.ui.icons.miuix.extended.Theme
import com.android.bilix.app.core.ui.icons.miuix.extended.TopDownloads

private enum class HomeNavigationIconRole {
    HOME,
    DYNAMIC,
    STORY,
    HISTORY,
    LISTEN_VIDEO,
    PROFILE,
    FAVORITE,
    FAVORITE_SUBSCRIBED,
    LIVE,
    WATCH_LATER,
    SETTINGS,
    PLUGINS,
    FOLLOW,
    POPULAR,
    ANIME,
    GAME,
    PARTITION,
    KNOWLEDGE,
    TECH,
    SUBSCRIPTIONS,
}

internal enum class HomeNavigationIconSource {
    MIUIX,
}

private fun resolveHomeNavigationIconRole(tabId: String): HomeNavigationIconRole = when (tabId.trim().uppercase()) {
    "HOME", "RECOMMEND" -> HomeNavigationIconRole.HOME
    "DYNAMIC" -> HomeNavigationIconRole.DYNAMIC
    "STORY" -> HomeNavigationIconRole.STORY
    "HISTORY" -> HomeNavigationIconRole.HISTORY
    "LISTEN_VIDEO" -> HomeNavigationIconRole.LISTEN_VIDEO
    "PROFILE" -> HomeNavigationIconRole.PROFILE
    "FAVORITE" -> HomeNavigationIconRole.FAVORITE
    "FAVORITE_SUBSCRIBED" -> HomeNavigationIconRole.FAVORITE_SUBSCRIBED
    "LIVE" -> HomeNavigationIconRole.LIVE
    "WATCHLATER", "WATCH_LATER" -> HomeNavigationIconRole.WATCH_LATER
    "SETTINGS" -> HomeNavigationIconRole.SETTINGS
    "PLUGINS" -> HomeNavigationIconRole.PLUGINS
    "FOLLOW" -> HomeNavigationIconRole.FOLLOW
    "POPULAR" -> HomeNavigationIconRole.POPULAR
    "ANIME" -> HomeNavigationIconRole.ANIME
    "GAME" -> HomeNavigationIconRole.GAME
    "PARTITION" -> HomeNavigationIconRole.PARTITION
    "KNOWLEDGE" -> HomeNavigationIconRole.KNOWLEDGE
    "TECH" -> HomeNavigationIconRole.TECH
    "SUBSCRIPTIONS" -> HomeNavigationIconRole.SUBSCRIPTIONS
    else -> HomeNavigationIconRole.HOME
}

internal fun resolveMiuixPreferredHomeNavigationIconSource(
    tabId: String,
): HomeNavigationIconSource {
    resolveHomeNavigationIconRole(tabId)
    return HomeNavigationIconSource.MIUIX
}

/**
 * 首页底栏、侧栏和顶部分区的唯一图标入口。
 */
@Composable
internal fun resolveMiuixPreferredHomeNavigationIcon(
    tabId: String,
    selected: Boolean = false,
): ImageVector {
    val role = resolveHomeNavigationIconRole(tabId)
    return resolveMiuixHomeNavigationIcon(role, selected)
}

/** Top tabs share the same selected glyph for the same role. */
private fun resolveMiuixNavigationFilledResource(role: HomeNavigationIconRole): Int? = when (role) {
    HomeNavigationIconRole.HOME -> R.drawable.ms_home_fill_24
    HomeNavigationIconRole.DYNAMIC -> R.drawable.bp_nav_community_filled_24
    HomeNavigationIconRole.STORY, HomeNavigationIconRole.ANIME -> R.drawable.ic_home_nav_story_filled
    HomeNavigationIconRole.HISTORY -> R.drawable.ms_history_fill_24
    HomeNavigationIconRole.LISTEN_VIDEO -> R.drawable.bp_nav_music_filled_24
    HomeNavigationIconRole.PROFILE -> R.drawable.ic_home_nav_profile_filled
    HomeNavigationIconRole.FAVORITE -> R.drawable.bp_nav_favorite_filled_24
    HomeNavigationIconRole.FAVORITE_SUBSCRIBED -> R.drawable.ph_bookmarks_24
    HomeNavigationIconRole.LIVE -> R.drawable.ic_home_nav_live_filled
    HomeNavigationIconRole.WATCH_LATER -> R.drawable.ms_watch_later_fill_24
    HomeNavigationIconRole.SETTINGS -> null
    HomeNavigationIconRole.PLUGINS -> R.drawable.bp_nav_folder_filled_24
    HomeNavigationIconRole.FOLLOW -> R.drawable.ms_person_fill_24
    HomeNavigationIconRole.POPULAR -> R.drawable.ms_trending_up_fill_24
    HomeNavigationIconRole.GAME -> R.drawable.bp_nav_store_filled_24
    HomeNavigationIconRole.PARTITION -> R.drawable.ms_grid_view_fill_24
    HomeNavigationIconRole.KNOWLEDGE -> R.drawable.bp_nav_notes_filled_24
    HomeNavigationIconRole.TECH -> R.drawable.bp_nav_palette_filled_24
    HomeNavigationIconRole.SUBSCRIPTIONS -> R.drawable.ms_rss_feed_24
}

/**
 * 底栏与侧栏的图标资源：同一套导航图标提供两个槽位，
 * 未选中用描边（Regular），选中用实心（Fill）。
 * 选中状态由调用方传入的真实 [selected] 决定，不从样式名或资源名推断。
 * 顶部分区仍沿用 [resolveMiuixPreferredHomeNavigationIcon] 的共享映射。
 */
@DrawableRes
internal fun resolveHomeNavigationIconResource(
    item: BottomNavItem,
    selected: Boolean,
): Int = when (item) {
    BottomNavItem.HOME ->
        if (selected) R.drawable.nav_icon_home_filled else R.drawable.nav_icon_home_outline
    BottomNavItem.DYNAMIC ->
        if (selected) R.drawable.nav_icon_dynamic_filled else R.drawable.nav_icon_dynamic_outline
    BottomNavItem.STORY ->
        if (selected) R.drawable.nav_icon_story_filled else R.drawable.nav_icon_story_outline
    BottomNavItem.HISTORY ->
        if (selected) R.drawable.nav_icon_history_filled else R.drawable.nav_icon_history_outline
    BottomNavItem.LISTEN_VIDEO ->
        if (selected) R.drawable.nav_icon_listen_video_filled else R.drawable.nav_icon_listen_video_outline
    BottomNavItem.PROFILE ->
        if (selected) R.drawable.nav_icon_profile_filled else R.drawable.nav_icon_profile_outline
    BottomNavItem.FAVORITE ->
        if (selected) R.drawable.nav_icon_favorite_filled else R.drawable.nav_icon_favorite_outline
    BottomNavItem.FAVORITE_SUBSCRIBED ->
        if (selected) R.drawable.nav_icon_favorite_subscribed_filled
        else R.drawable.nav_icon_favorite_subscribed_outline
    BottomNavItem.SUBSCRIPTIONS ->
        if (selected) R.drawable.nav_icon_subscriptions_filled else R.drawable.nav_icon_subscriptions_outline
    BottomNavItem.LIVE ->
        if (selected) R.drawable.nav_icon_live_filled else R.drawable.nav_icon_live_outline
    BottomNavItem.WATCHLATER ->
        if (selected) R.drawable.nav_icon_watchlater_filled else R.drawable.nav_icon_watchlater_outline
    BottomNavItem.SETTINGS ->
        if (selected) R.drawable.nav_icon_settings_filled else R.drawable.nav_icon_settings_outline
    BottomNavItem.PLUGINS ->
        if (selected) R.drawable.nav_icon_plugins_filled else R.drawable.nav_icon_plugins_outline
}

/**
 * 底栏「侧栏」入口的 Phosphor 图标对：未选中描边（Regular），选中实心（Fill）。
 * 之前的 Material / miuix 分支在这里给出两套不同图形，现在两套主题共用同一对图标。
 */
@DrawableRes
internal fun resolveHomeNavigationSidebarIconResource(selected: Boolean): Int =
    if (selected) R.drawable.nav_icon_sidebar_filled else R.drawable.nav_icon_sidebar_outline

/** 底栏「搜索」入口的 Phosphor 图标对：未选中描边（Regular），选中实心（Fill）。 */
@DrawableRes
internal fun resolveHomeNavigationSearchIconResource(selected: Boolean): Int =
    if (selected) R.drawable.nav_icon_search_filled else R.drawable.nav_icon_search_outline

@Composable
internal fun resolveMiuixBottomNavigationIcon(
    item: BottomNavItem,
    selected: Boolean,
): ImageVector = ImageVector.vectorResource(resolveHomeNavigationIconResource(item, selected))

@Composable
private fun resolveMiuixHomeNavigationIcon(
    role: HomeNavigationIconRole,
    selected: Boolean,
): ImageVector {
    if (selected) {
        val filledResource = resolveMiuixNavigationFilledResource(role)
        if (filledResource != null) return ImageVector.vectorResource(filledResource)
    }
    return when (role) {
        HomeNavigationIconRole.HOME -> ImageVector.vectorResource(R.drawable.bp_nav_home_outline_24)
        HomeNavigationIconRole.DYNAMIC -> MiuixIcons.Light.Community
        HomeNavigationIconRole.STORY -> MiuixIcons.Light.Play
        HomeNavigationIconRole.HISTORY -> ImageVector.vectorResource(R.drawable.bp_nav_history_outline_24)
        HomeNavigationIconRole.LISTEN_VIDEO -> MiuixIcons.Light.Music
        HomeNavigationIconRole.PROFILE -> MiuixIcons.Light.ContactsCircle
        HomeNavigationIconRole.FAVORITE -> MiuixIcons.Light.Favorites
        HomeNavigationIconRole.FAVORITE_SUBSCRIBED -> MiuixIcons.Light.Tasks
        HomeNavigationIconRole.LIVE -> MiuixIcons.Light.Recording
        HomeNavigationIconRole.WATCH_LATER -> MiuixIcons.Light.Stopwatch
        HomeNavigationIconRole.SETTINGS -> if (selected) MiuixIcons.Demibold.Settings else MiuixIcons.Light.Settings
        HomeNavigationIconRole.PLUGINS -> MiuixIcons.Light.Folder
        HomeNavigationIconRole.FOLLOW -> MiuixIcons.Light.Contacts
        HomeNavigationIconRole.POPULAR -> MiuixIcons.Light.TopDownloads
        HomeNavigationIconRole.ANIME -> MiuixIcons.Light.Play
        HomeNavigationIconRole.GAME -> MiuixIcons.Light.Store
        HomeNavigationIconRole.PARTITION -> MiuixIcons.Light.GridView
        HomeNavigationIconRole.KNOWLEDGE -> MiuixIcons.Light.Notes
        HomeNavigationIconRole.TECH -> MiuixIcons.Light.Theme
        HomeNavigationIconRole.SUBSCRIPTIONS -> ImageVector.vectorResource(R.drawable.ms_rss_feed_24)
    }
}
