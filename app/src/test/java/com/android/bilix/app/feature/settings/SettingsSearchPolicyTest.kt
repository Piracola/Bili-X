package com.android.bilix.app.feature.settings

import com.android.bilix.app.core.util.PinyinUtils
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsSearchPolicyTest {

    @Test
    fun dynamicCommentPreviewTitleAndAliasesOpenHomeCategory() {
        listOf("显示动态评论提示", "动态评论摘要", "动态评论预览", "相关评论").forEach { query ->
            val result = resolveSettingsSearchResults(query)
                .first { it.settingId == "home.dynamic_comment_preview_visible" }

            assertEquals(SettingsSearchTarget.HOME_FEED, result.target)
            assertEquals(SettingsRootCategory.HOME_RECOMMENDATION, result.page)
            assertEquals("home_options", result.focusId)
            assertEquals(
                com.android.bilix.app.navigation3.BiliPaiNavKey.HomeSettings,
                resolveSettingsSearchNavigation(result),
            )
        }
    }

    @Test
    fun blankQuery_returnsEmptyList() {
        val results = resolveSettingsSearchResults("   ")

        assertTrue(results.isEmpty())
    }

    @Test
    fun queryByChineseKeyword_hitsExpectedSetting() {
        val results = resolveSettingsSearchResults("缓存")

        assertTrue(results.any { it.target == SettingsSearchTarget.CLEAR_CACHE })
    }

    @Test
    fun personalizationSwitchRemainsSearchable() {
        val result = resolveSettingsSearchResults("个性化搜索推荐").first()
        assertEquals("privacy.search_suggestions_enabled", result.settingId)
        assertEquals(SettingsSearchTarget.BOTTOM_BAR, result.target)
        assertEquals("navigation_search_display", result.focusId)
        assertEquals(com.android.bilix.app.navigation3.BiliPaiNavKey.BottomBarSettings, resolveSettingsSearchNavigation(result))
    }

    @Test
    fun queryByMessageNotificationTitleOrAlias_hitsMessageNotificationSetting() {
        val byTitle = resolveSettingsSearchResults("消息通知")
        val byAlias = resolveSettingsSearchResults("后台消息")

        assertEquals(
            SettingsSearchTarget.MESSAGE_NOTIFICATION,
            byTitle.firstOrNull()?.target
        )
        assertEquals(
            SettingsSearchTarget.MESSAGE_NOTIFICATION,
            byAlias.firstOrNull()?.target
        )
    }

    @Test
    fun naturalLanguageQueryContainingSettingName_hitsExpectedSetting() {
        val results = resolveSettingsSearchResults("怎么清除应用缓存释放空间")

        assertEquals(SettingsSearchTarget.CLEAR_CACHE, results.firstOrNull()?.target)
    }

    @Test
    fun queryByEnglishAlias_isCaseInsensitive() {
        val results = resolveSettingsSearchResults("gItHuB")

        assertTrue(results.any { it.target == SettingsSearchTarget.OPEN_SOURCE_HOME })
    }

    @Test
    fun prefixMatch_ranksBeforeGenericContains() {
        val results = resolveSettingsSearchResults("检查")

        assertEquals(SettingsSearchTarget.CHECK_UPDATE, results.firstOrNull()?.target)
    }

    @Test
    fun limit_isRespected() {
        val results = resolveSettingsSearchResults("设", maxResults = 3)

        assertEquals(3, results.size)
    }

    @Test
    fun queryByShareKeyword_hitsSettingsShareEntry() {
        val results = resolveSettingsSearchResults("导入")

        assertTrue(results.any { it.target == SettingsSearchTarget.SETTINGS_SHARE })
    }

    @Test
    fun queryByGlassKeyword_hitsAppearanceEntry() {
        val results = resolveSettingsSearchResults("玻璃")

        assertTrue(results.any { it.target == SettingsSearchTarget.APPEARANCE })
    }

    @Test
    fun cardEffectsOpenThePageThatOwnsEachControl() {
        val glass = resolveSettingsSearchResults("卡片毛玻璃")
        val tint = resolveSettingsSearchResults("卡片动态取色")

        assertEquals("appearance.home_card_frosted_glass_enabled", glass.first().settingId)
        assertEquals(SettingsSearchTarget.ANIMATION, glass.first().target)
        assertEquals("appearance.home_card_dynamic_tint_enabled", tint.first().settingId)
        assertEquals(SettingsSearchTarget.HOME_FEED, tint.first().target)
    }

    @Test
    fun queryByUpBadgeKeyword_hitsHomeEntry() {
        val results = resolveSettingsSearchResults("UP主标识")

        assertTrue(results.any { it.target == SettingsSearchTarget.HOME_FEED })
    }

    @Test
    fun queryByHomeFeedCardWidth_hitsHomeEntry() {
        val results = resolveSettingsSearchResults("推荐流卡片宽度")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.HOME_FEED &&
                    it.focusId == SettingsSearchFocusIds.HOME_OVERVIEW
            }
        )
    }

    @Test
    fun queryByRetiredHomeGlassBadges_returnsNoSettingsResult() {
        val results = resolveSettingsSearchResults("封面玻璃样式") +
            resolveSettingsSearchResults("信息区玻璃样式")

        assertTrue(
            results.none {
                it.target == SettingsSearchTarget.HOME_FEED &&
                    it.focusId == SettingsSearchFocusIds.HOME_OVERVIEW
            }
        )
    }

    @Test
    fun queryByMd3Alias_hitsAppearanceEntry() {
        val results = resolveSettingsSearchResults("md3")

        assertTrue(results.any { it.target == SettingsSearchTarget.APPEARANCE })
        val appearance = results.first { it.target == SettingsSearchTarget.INTERFACE_THEME }
        assertEquals(com.android.bilix.app.navigation3.BiliPaiNavKey.AppearanceSettings, resolveSettingsSearchNavigation(appearance))
    }

    @Test
    fun queryByCustomMd3Color_focusesAppearanceThemeSection() {
        val results = resolveSettingsSearchResults("自定义md3颜色")

        assertEquals("自定义主题颜色", results.firstOrNull()?.title)
        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.APPEARANCE &&
                    it.focusId == SettingsSearchFocusIds.APPEARANCE_THEME
            }
        )
    }

    @Test
    fun queryByAndroidNativeLiquidGlass_focusesAnimationGlassSection() {
        val result = resolveSettingsSearchResults("安卓原生液态玻璃").firstOrNull()

        assertEquals(SettingsSearchTarget.ANIMATION, result?.target)
        assertEquals("animation_glass", result?.focusId)
    }

    @Test
    fun queryByRefreshRate_focusesAppearanceDisplayMode() {
        val result = resolveSettingsSearchResults("刷新率").firstOrNull()

        assertEquals("屏幕刷新率", result?.title)
        assertEquals(SettingsSearchTarget.APPEARANCE, result?.target)
        assertEquals(SettingsSearchFocusIds.APPEARANCE_THEME, result?.focusId)
    }

    @Test
    fun queryByClearBottomBarGlass_noLongerFocusesBottomBarPreset() {
        val results = resolveSettingsSearchResults("通透玻璃")

        assertTrue(
            results.none {
                it.target == SettingsSearchTarget.ANIMATION &&
                    it.focusId == SettingsSearchFocusIds.ANIMATION_VISUAL_EFFECTS
            }
        )
    }

    @Test
    fun queryByBottomBarLiquidGlass_focusesGlobalAppearanceEntry() {
        val result = resolveSettingsSearchResults("底栏液态玻璃").firstOrNull()

        assertEquals(SettingsSearchTarget.ANIMATION, result?.target)
        assertEquals("animation_glass", result?.focusId)
    }

    @Test
    fun queryByTopDockLiquidGlass_focusesGlobalAppearanceEntry() {
        val result = resolveSettingsSearchResults("顶部dock栏液态玻璃").firstOrNull()

        assertEquals(SettingsSearchTarget.ANIMATION, result?.target)
        assertEquals("animation_glass", result?.focusId)
    }

    @Test
    fun queryByHomeSearchLiquidGlass_focusesGlobalAppearanceEntry() {
        val result = resolveSettingsSearchResults("首页搜索框液态玻璃").firstOrNull()

        assertEquals(SettingsSearchTarget.ANIMATION, result?.target)
        assertEquals("animation_glass", result?.focusId)
    }

    @Test
    fun queryByOldBackdropNativeName_returnsNoSettingsResult() {
        val legacyQuery = listOf("Back", "drop", " 原生").joinToString("")
        val results = resolveSettingsSearchResults(legacyQuery)

        assertTrue(results.none { it.target == SettingsSearchTarget.ANIMATION })
    }

    @Test
    fun queryByPinyin_hitsChineseAlias() {
        val results = resolveSettingsSearchResults("waiguan")
        val appearance = results.first { it.target == SettingsSearchTarget.INTERFACE_THEME }
        assertEquals(
            com.android.bilix.app.navigation3.BiliPaiNavKey.AppearanceSettings,
            resolveSettingsSearchNavigation(appearance),
        )
    }

    @Test
    fun predictiveBackOpensTheAnimationControl() {
        val result = resolveSettingsSearchResults("预测性返回").first { it.settingId == "animation.predictive_back_enabled" }
        assertEquals(SettingsSearchTarget.ANIMATION, result.target)
        assertEquals("animation_card", result.focusId)
    }

    @Test
    fun predictiveBackPreviewAliasOpensTheAnimationControl() {
        val result = resolveSettingsSearchResults("预测性返回预览").first { it.settingId == "animation.predictive_back_enabled" }
        assertEquals(SettingsSearchTarget.ANIMATION, result.target)
        assertEquals(com.android.bilix.app.navigation3.BiliPaiNavKey.AnimationSettings, resolveSettingsSearchNavigation(result))
    }

    @Test
    fun queryByPictureInPicture_hitsPlaybackEntry() {
        val results = resolveSettingsSearchResults("画中画")

        assertTrue(results.any { it.target == SettingsSearchTarget.PLAYBACK })
    }

    @Test
    fun queryByPlayedVideoLocatePrompt_hitsPlaybackEntry() {
        val results = resolveSettingsSearchResults("刚刚看过")

        assertTrue(results.any { it.target == SettingsSearchTarget.PLAYBACK })
    }

    @Test
    fun queryByAttentionDanmaku_fallsBackToPlaybackPanelEntry() {
        // 设置页里的「隐藏视频内互动提示」已移除、开关移入播放器弹幕面板，
        // 因此该关键词不再指向评论区设置项，落到播放器「播放操作与内容显示」这一条。
        val results = resolveSettingsSearchResults("关注点赞弹幕")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_INTERACTION
            }
        )
        assertTrue(
            results.none { it.settingId == "playback.hide_interactive_command_danmaku" }
        )
    }

    @Test
    fun queryByDisableEntryAutoplay_hitsPlaybackInteractionEntry() {
        val results = resolveSettingsSearchResults("进入视频不要自动播放")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_INTERACTION
            }
        )
    }

    @Test
    fun queryByVideoInfoDefaultExpanded_hitsPlaybackInteractionEntry() {
        val results = resolveSettingsSearchResults("默认展开视频简介")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_COMMENTS
            }
        )
    }

    @Test
    fun queryByVideoNote_hitsPlaybackInteractionEntry() {
        val results = resolveSettingsSearchResults("默认折叠视频笔记")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_COMMENTS
            }
        )
    }

    @Test
    fun queryBySubReply_hitsPlaybackFullscreenEntry() {
        val results = resolveSettingsSearchResults("楼中楼")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_FULLSCREEN
            }
        )
    }

    @Test
    fun queryByDoubleTapSeek_hitsPlaybackInteractionEntry() {
        val results = resolveSettingsSearchResults("取消双击跳转")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_INTERACTION
            }
        )
    }

    @Test
    fun queryByAutoRotate_hitsPlaybackEntry() {
        val results = resolveSettingsSearchResults("自动横竖屏")

        assertTrue(results.any { it.target == SettingsSearchTarget.PLAYBACK })
    }

    @Test
    fun queryByHideVideoPageStatusBar_hitsPlaybackFullscreenEntry() {
        val results = resolveSettingsSearchResults("播放页隐藏状态栏")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_FULLSCREEN
            }
        )
    }

    @Test
    fun queryByTabletCommentPanelWidth_hitsPlaybackFullscreenEntry() {
        val results = resolveSettingsSearchResults("平板评论区宽度")

        assertTrue(
            results.any {
                it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_FULLSCREEN
            }
        )
    }

    @Test
    fun queryByCommentFraudDetection_hitsPlaybackCommentsEntry() {
        val results = resolveSettingsSearchResults("发评反诈")

        assertTrue(
            results.any {
                it.settingId == "playback.comment_fraud_detection_enabled" &&
                    it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_COMMENTS
            }
        )
    }

    @Test
    fun queryByCommentDecorations_hitsPlaybackCommentsEntry() {
        val results = resolveSettingsSearchResults("个性装扮")

        assertTrue(
            results.any {
                it.settingId == "playback.comment_member_decorations_enabled" &&
                    it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_COMMENTS
            }
        )
    }

    @Test
    fun queryByCommentCollapsedPreviewLimit_hitsPlaybackCommentsEntry() {
        val results = resolveSettingsSearchResults("评论折叠数量")

        assertTrue(
            results.any {
                it.settingId == "playback.comment_collapsed_reply_preview_limit" &&
                    it.target == SettingsSearchTarget.PLAYBACK &&
                    it.focusId == SettingsSearchFocusIds.PLAYBACK_COMMENTS
            }
        )
    }

    @Test
    fun queryByImageSaveLocation_hitsImageSavePathEntry() {
        val results = resolveSettingsSearchResults("图片保存位置")

        assertTrue(results.any { it.target == SettingsSearchTarget.IMAGE_SAVE_PATH })
    }

    @Test
    fun queryByAppScreenshotGesture_hitsPlaybackEntry() {
        val results = resolveSettingsSearchResults("应用内干净截图")

        assertTrue(results.any { it.target == SettingsSearchTarget.FULLSCREEN_GESTURE })
    }

    @Test
    fun queryByRegionScreenshot_hitsPlaybackEntry() {
        val results = resolveSettingsSearchResults("手选区域")

        assertTrue(results.any { it.target == SettingsSearchTarget.FULLSCREEN_GESTURE })
    }

    @Test
    fun sceneQueries_hitDedicatedRootEntries() {
        assertTrue(resolveSettingsSearchResults("顶部标签").any { it.target == SettingsSearchTarget.NAVIGATION })
        assertTrue(resolveSettingsSearchResults("首页壁纸").any { it.target == SettingsSearchTarget.HOME_FEED })
        assertTrue(resolveSettingsSearchResults("评论装扮").any { it.target == SettingsSearchTarget.INTERACTION_COMMENT })
        assertTrue(resolveSettingsSearchResults("IP属地").any { it.settingId == "playback.comment_ip_location_enabled" })
        assertTrue(resolveSettingsSearchResults("显示性别").any { it.settingId == "playback.comment_sex_enabled" })
        assertTrue(resolveSettingsSearchResults("WebDAV").any { it.target == SettingsSearchTarget.DATA_BACKUP })
    }

    @Test
    fun queryByAutoCheckUpdate_hitsCheckUpdateEntry() {
        val results = resolveSettingsSearchResults("自动检查更新")

        assertTrue(results.any { it.target == SettingsSearchTarget.CHECK_UPDATE })
    }

    @Test
    fun queryByBottomBar_hitsBottomBarSettingsEntry() {
        assertTrue(resolveSettingsSearchResults("底栏").any { it.target == SettingsSearchTarget.BOTTOM_BAR })
    }

    @Test
    fun queryByHomeTopRightMessage_hitsTopTabManagementEntry() {
        val first = resolveSettingsSearchResults("首页右上角消息").firstOrNull()

        assertEquals(SettingsSearchTarget.BOTTOM_BAR, first?.target)
        assertEquals(SettingsSearchFocusIds.BOTTOM_BAR_TOP_TABS, first?.focusId)
    }

    @Test
    fun queryBySidebarNavigation_hitsNavigationSettingsEntry() {
        val result = resolveSettingsSearchResults("侧边导航栏").firstOrNull {
            it.target == SettingsSearchTarget.BOTTOM_BAR &&
                it.focusId == SettingsSearchFocusIds.BOTTOM_BAR_TABLET
        }

        assertEquals("平板侧边导航栏", result?.title)
        assertEquals("导航设置", result?.section)
    }
    @Test
    fun allRestoredCommentSettingsHaveConcreteSearchDestinations() {
        val restored = settingsItemDirectory.filter { it.page == SettingsRootCategory.COMMENTS_CONTENT }
        val expected = setOf(
            "playback.video_info_default_expanded", "playback.video_argue_msg_shown",
            "playback.comment_ip_location_enabled", "playback.comment_sex_enabled",
            "playback.detailed_comment_time_enabled", "playback.show_video_detail_comment_count",
            "playback.video_ai_summary_entry_enabled", "playback.video_detail_bgm_visible",
            "playback.video_note_enabled", "playback.video_note_default_collapsed",
            "playback.double_tap_like", "playback.favorite_quick_save_default_folder",
            "content.hide_ai_replies", "playback.sub_reply_threaded_enabled",
            "playback.sub_reply_loaded_count_enabled", "playback.comment_fraud_detection_enabled",
            "playback.comment_member_decorations_enabled", "playback.comment_hide_search_keywords",
            "playback.video_tag_size_preset", "playback.comment_collapsed_reply_preview_limit",
        )
        assertEquals(expected.size, restored.size)
        assertEquals(expected, restored.map { it.settingId }.toSet())
        restored.forEach { item ->
            val result = resolveSettingsSearchResults(item.title)
                .first { it.settingId == item.settingId }
            assertEquals(SettingsSearchFocusIds.PLAYBACK_COMMENTS, result.focusId)
            assertEquals(com.android.bilix.app.navigation3.BiliPaiNavKey.PlaybackSettings,
                resolveSettingsSearchNavigation(result))
            assertTrue(result.path.contains("播放设置 / 互动与评论"))
        }
    }

    @Test
    fun queryByRemovedDanmakuCloudSync_returnsNoSettingResult() {
        listOf("同步弹幕设置到账号", "弹幕云同步", "弹幕设置同步").forEach { query ->
            val results = resolveSettingsSearchResults(query, Int.MAX_VALUE)
            assertTrue(
                results.none {
                    it.settingId == "playback.danmaku_cloud_sync_enabled" ||
                        it.focusId == SettingsSearchFocusIds.PLAYBACK_INTERACTION
                },
                "Unexpected result for removed setting query: $query -> $results"
            )
        }
    }

    @Test
    fun queryByGamepadKeywords_hitsGamepadControlModule() {
        listOf("手柄", "PS5", "Switch", "隐藏提示栏", "自定义键位").forEach { query ->
            assertTrue(
                resolveSettingsSearchResults(query).any { it.target == SettingsSearchTarget.GAMEPAD_CONTROL },
                "Expected query '$query' to match GAMEPAD_CONTROL",
            )
        }
        assertTrue(
            resolveSettingsSearchResults("隐藏底部显示键位").any {
                it.target == SettingsSearchTarget.GAMEPAD_CONTROL &&
                    it.settingId == "gamepad.hide_bottom_key_hints"
            },
            "Expected query '隐藏底部显示键位' to hit gamepad.hide_bottom_key_hints",
        )
    }

    @Test
    fun playbackSettingsPathsDeduplicateRepeatedOwnerAndPageSegments() {
        val result = resolveSettingsSearchResults("全屏")
            .first { it.settingId == "playback.fullscreen_action_counts" }
        assertEquals("设置 / 播放设置 / 全屏与手势", result.path)
    }

    @Test
    fun unifiedEndScreenNextPromptMatchesLegacyAliasesAndRemovesRetiredId() {
        listOf(
            "片尾下一集提示",
            "接下来观看",
            "接下来观看卡片",
            "片尾即将播放倒计时",
            "片尾推荐",
            "即将播放浮卡",
            "连播倒计时",
        ).forEach { query ->
            val results = resolveSettingsSearchResults(query, Int.MAX_VALUE)
            assertTrue(
                results.any {
                    it.settingId == "playback.next_watch_hint_enabled" &&
                        it.focusId == SettingsSearchFocusIds.PLAYBACK_INTERACTION
                },
                "Expected '$query' to resolve to playback.next_watch_hint_enabled, got $results",
            )
            assertTrue(
                results.none { it.settingId == "playback.end_screen_next_countdown_enabled" },
                "Retired settingId should not appear for '$query'",
            )
        }
    }

    @Test
    fun completionKeepsakePromptSettingIsSearchableByTitleAndAliases() {
        listOf("完结纪念弹窗", "完结短评", "完结撒花", "播完弹窗", "合集完结", "追番完结").forEach { query ->
            val results = resolveSettingsSearchResults(query, Int.MAX_VALUE)
            assertTrue(
                results.any {
                    it.settingId == "playback.completion_keepsake_prompt_enabled" &&
                        it.focusId == SettingsSearchFocusIds.PLAYBACK_INTERACTION
                },
                "Expected '$query' to match playback.completion_keepsake_prompt_enabled, got $results",
            )
        }
    }

    @Test
    fun catalogRefreshesAfterAnInPlaceAliasChangeWithEqualHash() {
        val id = "playback.comment_member_decorations_enabled"
        val first = "AaUniqueAlias"
        val second = "BBUniqueAlias"
        assertEquals(first.hashCode(), second.hashCode())
        val terms = mutableListOf(first)
        val aliases = mapOf(id to terms)
        fun hits(query: String) = resolveSettingsSearchResults(
            query, Int.MAX_VALUE, localizedAliasesBySettingId = aliases
        ).any { it.settingId == id }
        assertTrue(hits(first))
        terms[0] = second
        assertTrue(hits(second))
        assertTrue(!hits(first))
    }

    @Test
    fun limitedResultsKeepTheSameOrderAfterAliasDeduplication() {
        val id = "playback.comment_member_decorations_enabled"
        val alias = "评论装扮"
        val aliases = mapOf(id to listOf(alias, alias, alias))
        val results = resolveSettingsSearchResults(alias, Int.MAX_VALUE, localizedAliasesBySettingId = aliases)
        assertEquals(1, results.count { it.settingId == id })
        assertEquals(results.distinctBy { it.settingId }, results)
        for (limit in listOf(0, 1, 3, 20)) {
            assertEquals(
                results.take(limit),
                resolveSettingsSearchResults(alias, limit, localizedAliasesBySettingId = aliases),
            )
        }
    }

    @Test
    fun warmCatalog_keepsSearchResultsIdentical() {
        val queries = listOf("缓存", "外观", "waiguan", "底栏", "md3")
        val beforeWarmup = queries.map { resolveSettingsSearchResults(it, Int.MAX_VALUE) }

        warmSettingsSearchCatalog()

        val afterWarmup = queries.map { resolveSettingsSearchResults(it, Int.MAX_VALUE) }
        assertEquals(beforeWarmup, afterWarmup)
    }

    @Test
    fun warmCatalog_developerEntriesFollowDeveloperModeFlag() {
        warmSettingsSearchCatalog(includeDeveloperSettings = true)
        val withDeveloper = resolveSettingsSearchResults(
            query = "折叠屏动效诊断",
            maxResults = Int.MAX_VALUE,
            includeDeveloperSettings = true,
        )

        warmSettingsSearchCatalog(includeDeveloperSettings = false)
        val withoutDeveloper = resolveSettingsSearchResults(
            query = "折叠屏动效诊断",
            maxResults = Int.MAX_VALUE,
            includeDeveloperSettings = false,
        )

        assertTrue(withDeveloper.any { it.settingId == "diagnostics.foldable_unfold_diagnostics" })
        assertTrue(withoutDeveloper.none { it.settingId == "diagnostics.foldable_unfold_diagnostics" })
    }

    @Test
    fun pinyinIndex_exposesFullPinyinAndInitials() {
        val (full, initials) = PinyinUtils.pinyinIndex("外观")

        assertEquals("waiguan", full)
        assertEquals("wg", initials)
    }

}
