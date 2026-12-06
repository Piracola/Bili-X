package com.android.bilix.app.core.ui

import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.automirrored.filled.ArrowBack
import com.android.bilix.app.core.ui.icons.automirrored.outlined.Comment
import com.android.bilix.app.core.ui.icons.automirrored.outlined.ExitToApp
import com.android.bilix.app.core.ui.icons.automirrored.outlined.KeyboardArrowRight
import com.android.bilix.app.core.ui.icons.filled.Clear
import com.android.bilix.app.core.ui.icons.filled.Search
import com.android.bilix.app.core.ui.icons.outlined.AutoAwesome
import com.android.bilix.app.core.ui.icons.outlined.BarChart
import com.android.bilix.app.core.ui.icons.outlined.BookmarkBorder
import com.android.bilix.app.core.ui.icons.outlined.FolderCopy
import com.android.bilix.app.core.ui.icons.outlined.Headphones
import com.android.bilix.app.core.ui.icons.outlined.History
import com.android.bilix.app.core.ui.icons.outlined.Home
import com.android.bilix.app.core.ui.icons.outlined.Info
import com.android.bilix.app.core.ui.icons.outlined.KeyboardArrowDown
import com.android.bilix.app.core.ui.icons.outlined.KeyboardArrowUp
import com.android.bilix.app.core.ui.icons.outlined.LiveTv
import com.android.bilix.app.core.ui.icons.outlined.Lock
import com.android.bilix.app.core.ui.icons.outlined.MailOutline
import com.android.bilix.app.core.ui.icons.outlined.Memory
import com.android.bilix.app.core.ui.icons.outlined.MusicNote
import com.android.bilix.app.core.ui.icons.outlined.NotificationsNone
import com.android.bilix.app.core.ui.icons.outlined.PersonAddAlt1
import com.android.bilix.app.core.ui.icons.outlined.PlayCircleOutline
import com.android.bilix.app.core.ui.icons.outlined.PlayArrow
import com.android.bilix.app.core.ui.icons.outlined.Share
import com.android.bilix.app.core.ui.icons.outlined.ThumbUpOffAlt
import com.android.bilix.app.core.ui.icons.outlined.Visibility
import com.android.bilix.app.core.ui.icons.outlined.VisibilityOff
import com.android.bilix.app.core.ui.icons.outlined.DynamicFeed
import com.android.bilix.app.core.ui.icons.outlined.Speed
import com.android.bilix.app.core.ui.icons.outlined.SwapHoriz
import com.android.bilix.app.core.ui.icons.outlined.SwapVert
import com.android.bilix.app.core.ui.icons.outlined.Timer
import com.android.bilix.app.core.ui.icons.outlined.TouchApp
import com.android.bilix.app.core.ui.icons.outlined.Wifi
import com.android.bilix.app.core.ui.icons.outlined.WatchLater
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 统一语义图标映射测试：MIUIX 与 MD3 共用同一套图标，无参数直接返回单一映射，
 * 不再按主题分发，也不再返回 Cupertino 图标。
 */
class AppIconsPresetPolicyTest {

    @Test
    fun `chrome icons map to unified vectors`() {
        assertEquals(Icons.AutoMirrored.Filled.ArrowBack, resolveAppBackIcon())
        assertEquals(Icons.Filled.Search, resolveAppSearchIcon())
        assertEquals(Icons.Filled.Clear, resolveAppClearIcon())
        assertEquals(Icons.AutoMirrored.Outlined.KeyboardArrowRight, resolveAppChevronForwardIcon())
        assertEquals(Icons.Outlined.KeyboardArrowDown, resolveAppChevronDownIcon())
        assertEquals(Icons.Outlined.KeyboardArrowUp, resolveAppChevronUpIcon())
    }

    @Test
    fun `service and panel icons map to unified vectors`() {
        assertEquals(Icons.Outlined.History, resolveAppHistoryIcon())
        assertEquals(Icons.Outlined.BookmarkBorder, resolveAppBookmarkIcon())
        assertEquals(Icons.Outlined.MailOutline, resolveAppInboxIcon())
        assertEquals(Icons.Filled.Search, resolveAppEmptyIcon())
        assertEquals(Icons.Outlined.LiveTv, resolveAppTvIcon())
        assertEquals(Icons.AutoMirrored.Outlined.ExitToApp, resolveAppLogoutIcon())
        assertEquals(Icons.Outlined.Timer, resolveAppTimerIcon())
        assertEquals(Icons.Outlined.MusicNote, resolveAppMusicIcon())
        assertEquals(Icons.Outlined.SwapHoriz, resolveAppFlipHorizontalIcon())
        assertEquals(Icons.Outlined.SwapVert, resolveAppFlipVerticalIcon())
        assertEquals(Icons.Outlined.Headphones, resolveAppHeadphonesIcon())
        assertEquals(Icons.Outlined.PlayCircleOutline, resolveAppQualityIcon())
        assertEquals(Icons.Outlined.Memory, resolveAppCodecIcon())
        assertEquals(Icons.Outlined.Speed, resolveAppSpeedIcon())
        assertEquals(Icons.Outlined.TouchApp, resolveAppGestureTapIcon())
        assertEquals(Icons.Outlined.Wifi, resolveAppWifiIcon())
        assertEquals(Icons.Outlined.PersonAddAlt1, resolveAppProfileAddIcon())
        assertEquals(Icons.Outlined.Lock, resolveAppLockIcon())
        assertEquals(Icons.Outlined.BarChart, resolveAppAnalyticsIcon())
        assertEquals(Icons.Outlined.Info, resolveAppInfoIcon())
        assertEquals(Icons.Outlined.NotificationsNone, resolveAppNotificationIcon())
        assertEquals(Icons.Outlined.AutoAwesome, resolveAppSparklesIcon())
        assertEquals(Icons.Outlined.WatchLater, resolveAppWatchLaterIcon())
        assertEquals(AppIcons.BiliCoin, resolveAppCoinIcon())
    }

    @Test
    fun `navigation and interaction icons map to unified vectors`() {
        assertEquals(Icons.Outlined.Home, resolveAppHomeIcon())
        assertEquals(Icons.Outlined.DynamicFeed, resolveAppDynamicIcon())
        assertEquals(Icons.Outlined.PlayArrow, resolveAppPlayIcon())
        assertEquals(Icons.Outlined.FolderCopy, resolveAppCollectionIcon())
        assertEquals(Icons.AutoMirrored.Outlined.Comment, resolveAppCommentIcon())
        assertEquals(Icons.Outlined.ThumbUpOffAlt, resolveAppLikeIcon())
        assertEquals(Icons.Outlined.Share, resolveAppShareIcon())
        assertEquals(Icons.Outlined.Visibility, resolveAppVisibilityOnIcon())
        assertEquals(Icons.Outlined.VisibilityOff, resolveAppVisibilityOffIcon())
    }

    @Test
    fun `platform icon helper collapses to the material vector`() {
        assertEquals(Icons.Outlined.Home, resolvePlatformIcon(Icons.Outlined.Home))
    }
}
