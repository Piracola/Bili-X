package com.android.bilix.app.feature.settings

import com.android.bilix.app.R
import com.android.bilix.app.core.ui.AppIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SettingsSearchUiPolicyTest {
    @Test
    fun telegramSearchResult_reusesSettingsSectionIconResource() {
        assertEquals(R.drawable.ic_telegram_mono, resolveSettingsEntryVisual(SettingsSearchTarget.TELEGRAM).iconResId)
    }

    @Test
    fun twitterSearchResult_usesTwitterIcon() {
        assertSame(AppIcons.Twitter, resolveSettingsEntryVisual(SettingsSearchTarget.TWITTER).icon)
    }

    @Test
    fun materialSearchResults_useSharedSettingsVectors() {
        assertEquals(R.drawable.ph_play_circle_24, resolveSettingsEntryVisual(SettingsSearchTarget.PLAYBACK).iconResId)
        assertEquals(R.drawable.ph_cloud_arrow_up_24, resolveSettingsEntryVisual(SettingsSearchTarget.WEBDAV_BACKUP).iconResId)
        assertEquals(R.drawable.ph_house_24, resolveSettingsEntryVisual(SettingsSearchTarget.HOME_FEED).iconResId)
    }

    @Test
    fun subtitleKeepsCompactListsBeforeSummaryAndOmitsBlankLines() {
        val list = resolveSettingsSearchResultTextLayout("", "说明", " 赞、币 ")
        assertEquals(null, list.trailingValue)
        assertEquals("当前：赞、币\n说明", list.subtitle)
        val blank = resolveSettingsSearchResultTextLayout("设置", " ", " ")
        assertEquals("设置", blank.subtitle)
        assertEquals(null, blank.trailingValue)
    }

    @Test
    fun longSearchResultValuesMoveIntoSubtitleToAvoidCrushingTitle() {
        val longLayout = resolveSettingsSearchResultTextLayout(
            path = "设置 / 播放设置 / 全屏与手势",
            summarySnippet = "横屏与竖屏全屏播放时显示主题色数量",
            currentValue = "点赞数、投币数、收藏数、分享数、评论数",
        )
        assertEquals(null, longLayout.trailingValue)
        assertEquals(
            "设置 / 播放设置 / 全屏与手势\n当前：点赞数、投币数、收藏数、分享数、评论数\n横屏与竖屏全屏播放时显示主题色数量",
            longLayout.subtitle,
        )

        val shortLayout = resolveSettingsSearchResultTextLayout(
            path = "设置 / 播放设置 / 全屏与手势",
            summarySnippet = "竖屏全屏键可进入刷视频",
            currentValue = "开启",
        )
        assertEquals("开启", shortLayout.trailingValue)
        assertEquals(
            "设置 / 播放设置 / 全屏与手势\n竖屏全屏键可进入刷视频",
            shortLayout.subtitle,
        )
    }
}
