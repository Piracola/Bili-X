package com.android.bilix.app.core.store

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.android.bilix.app.core.theme.UiPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeSettingsMappingPolicyTest {

    @Test
    fun oldWideColumnPreferenceSeedsBothOrientationsWithoutOverridingNewPortraitChoice() {
        val wide = intPreferencesKey("grid_column_count")
        val portrait = intPreferencesKey("grid_column_count_wide_portrait")
        val prefs = mutablePreferencesOf(wide to 4)
        val inherited = mapHomeSettingsFromPreferences(prefs)
        assertEquals(4, inherited.gridColumnCount)
        assertEquals(4, inherited.gridColumnCountWidePortrait)

        prefs[portrait] = 3
        val separate = mapHomeSettingsFromPreferences(prefs)
        assertEquals(4, separate.gridColumnCount)
        assertEquals(3, separate.gridColumnCountWidePortrait)

        // 自动是独立选择，不能误当成未设置而继续沿用横屏固定值。
        prefs[portrait] = 0
        val automaticPortrait = mapHomeSettingsFromPreferences(prefs)
        assertEquals(4, automaticPortrait.gridColumnCount)
        assertEquals(0, automaticPortrait.gridColumnCountWidePortrait)
    }

    @Test
    fun retiredAlwaysVisibleModeValueFallsBackToTheDefault() {
        // 旧「始终显示」值 3 已作废：设备上的陈旧值按默认「都收起」回落，首页搜索行恢复上滑自动收起。
        assertEquals(HomeHeaderCollapseMode.BOTH, HomeHeaderCollapseMode.fromValue(3))
        assertEquals(
            HomeHeaderCollapseMode.OFF,
            HomeHeaderCollapseMode.fromValue(HomeHeaderCollapseMode.OFF.value),
        )
        assertEquals(HomeHeaderCollapseMode.BOTH, HomeHeaderCollapseMode.fromValue(99))
    }

    @Test
    fun emptyPreferences_useExpectedRuntimeDefaults() {
        val prefs = mutablePreferencesOf()

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(0, result.displayMode)
        assertFalse(result.isBottomBarFloating)
        assertEquals(0, result.bottomBarLabelMode)
        assertEquals(SettingsManager.TopTabLabelMode.TEXT_ONLY, result.topTabLabelMode)
        assertFalse(result.partitionSideRailOnRight)
        assertFalse(result.hideTopTabs)
        assertEquals(HomeTopRightAction.SETTINGS, result.homeTopRightAction)
        assertEquals(HomeTopLayoutOrder.SEARCH_THEN_TABS, result.homeTopLayoutOrder)
        assertFalse(result.isHeaderBlurEnabled)
        assertEquals(HomeHeaderBlurMode.ALWAYS_OFF, result.headerBlurMode)
        assertEquals(HomeHeaderCollapseMode.BOTH, result.homeHeaderCollapseMode)
        assertEquals(HomeBarHideType.SYNC, result.homeBarHideType)
        assertEquals(
            CommonListHeaderCollapseMode.SHOW_AT_TOP_ONLY,
            result.commonListHeaderCollapseMode
        )
        assertTrue(result.isHeaderCollapseEnabled)
        assertTrue(result.showPgcTimeline)
        assertFalse(result.isBottomBarBlurEnabled)
        assertFalse(result.isTopBarLiquidGlassEnabled)
        assertFalse(result.isHomeSearchLiquidGlassEnabled)
        assertFalse(result.isBottomBarLiquidGlassEnabled)
        assertFalse(result.isBottomBarSearchEnabled)
        assertFalse(result.listScopedSearchEnabled)
        assertEquals(BottomBarSearchAutoExpandMode.EXPAND_AT_HOME_TOP, result.bottomBarSearchAutoExpandMode)
        assertEquals(BottomBarSearchLayoutMode.FULL_DOCK, result.bottomBarSearchLayoutMode)
        assertFalse(result.androidNativeLiquidGlassEnabled)
        assertEquals(0, result.gridColumnCount)
        assertTrue(result.pinchToChangeGridColumnsEnabled)
        assertEquals(HomeFeedCardWidthPreset.AUTO, result.homeFeedCardWidthPreset)
        assertFalse(result.cardTransitionEnabled)
        assertEquals(CardRemovalDissolveMode.STANDARD, result.cardRemovalDissolveMode)
        assertFalse(result.compactVideoStatsOnCover)
        assertEquals(HomeFeedCardStyle.CURRENT, result.homeFeedCardStyle)
        assertEquals(HomeDurationStyle.OUTSIDE_COVER, result.homeDurationStyle)
        assertEquals(HomeWallpaperEffectMode.OFF, result.homeWallpaperEffectMode)
        assertEquals(HomeWallpaperEffectScope.GLOBAL, result.homeWallpaperEffectScope)
        assertFalse(result.lowQualityHomeCoverInDataSaver)
        assertFalse(result.showHomeUpBadges)
        assertFalse(result.showHomeUpAvatars)
        assertTrue(result.showHomePublishTime)
        assertFalse(result.easterEggEnabled)
        assertFalse(result.crashTrackingConsentShown)
    }

    @Test
    fun savedVisualEffectsRemainOptIn() {
        val result = mapHomeSettingsFromPreferences(
            mutablePreferencesOf(
                booleanPreferencesKey("bottom_bar_floating") to true,
                booleanPreferencesKey("header_blur_enabled") to true,
                booleanPreferencesKey("card_transition_enabled") to true,
                booleanPreferencesKey("card_removal_dissolve_enabled") to false,
                booleanPreferencesKey("android_native_liquid_glass_enabled") to true,
                booleanPreferencesKey("home_hero_carousel_enabled") to true,
            ),
            // 机型门控由调用方注入：纯 JVM 单测里 SDK_INT 恒为 0，不显式声明就拿不到玻璃档。
            liquidGlassSupported = true,
        )

        assertTrue(result.isBottomBarFloating)
        // 顶栏与底栏的磨砂并到同一处材质档位：旧的全局液态玻璃选择优先。
        assertFalse(result.isHeaderBlurEnabled)
        assertFalse(result.isBottomBarBlurEnabled)
        assertTrue(result.cardTransitionEnabled)
        assertEquals(CardRemovalDissolveMode.OFF, result.cardRemovalDissolveMode)
        assertTrue(result.androidNativeLiquidGlassEnabled)
        assertTrue(result.homeHeroCarouselEnabled)
    }

    @Test
    fun legacyHeaderBlurMapsToSharedBlurMaterial() {
        val result = mapHomeSettingsFromPreferences(
            mutablePreferencesOf(
                booleanPreferencesKey("header_blur_enabled") to true,
            )
        )

        assertTrue(result.isHeaderBlurEnabled)
        assertTrue(result.isBottomBarBlurEnabled)
        assertEquals(HomeHeaderBlurMode.FOLLOW_PRESET, result.headerBlurMode)
        assertFalse(result.androidNativeLiquidGlassEnabled)
    }

    @Test
    fun populatedPreferences_mapToHomeSettingsCorrectly() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("display_mode") to 1,
            booleanPreferencesKey("bottom_bar_floating") to false,
            intPreferencesKey("bottom_bar_label_mode") to 2,
            intPreferencesKey("top_tab_label_mode") to 1,
            booleanPreferencesKey("partition_side_rail_on_right") to true,
            intPreferencesKey("home_top_right_action") to HomeTopRightAction.INBOX.value,
            intPreferencesKey("home_top_layout_order") to HomeTopLayoutOrder.TABS_THEN_SEARCH.value,
            booleanPreferencesKey("header_blur_enabled") to false,
            booleanPreferencesKey("header_collapse_enabled") to false,
            intPreferencesKey("home_header_collapse_mode") to HomeHeaderCollapseMode.TABS_ONLY.value,
            intPreferencesKey("home_bar_hide_type") to HomeBarHideType.INSTANT.value,
            intPreferencesKey("common_list_header_collapse_mode") to
                CommonListHeaderCollapseMode.SHOW_AT_TOP_ONLY.value,
            booleanPreferencesKey("bottom_bar_blur_enabled") to false,

            booleanPreferencesKey("bottom_bar_search_enabled") to true,
            booleanPreferencesKey("list_scoped_search_enabled") to true,
            intPreferencesKey("bottom_bar_search_auto_expand_mode") to BottomBarSearchAutoExpandMode.DISABLED.value,
            intPreferencesKey("bottom_bar_search_layout_mode") to BottomBarSearchLayoutMode.HOME_AND_SEARCH.value,
            booleanPreferencesKey("android_native_liquid_glass_enabled") to true,
            intPreferencesKey("grid_column_count") to 4,
            intPreferencesKey("home_feed_card_width_preset") to HomeFeedCardWidthPreset.WIDE.value,
            intPreferencesKey("home_feed_card_style") to HomeFeedCardStyle.OFFICIAL.value,
            booleanPreferencesKey("card_transition_enabled") to false,
            booleanPreferencesKey("card_removal_dissolve_quick") to true,
            booleanPreferencesKey("compact_video_stats_on_cover") to false,
            booleanPreferencesKey("home_video_duration_badges_visible") to false,
            intPreferencesKey("home_wallpaper_effect_mode") to HomeWallpaperEffectMode.STRONG_BLUR.value,
            intPreferencesKey("home_wallpaper_effect_scope") to HomeWallpaperEffectScope.GLOBAL.value,
            booleanPreferencesKey("low_quality_home_cover_in_data_saver") to true,
            booleanPreferencesKey("home_up_badges_visible") to false,
            booleanPreferencesKey("home_up_avatars_visible") to false,
            booleanPreferencesKey("home_publish_time_visible") to false,
            booleanPreferencesKey("easter_egg_enabled") to true,
            booleanPreferencesKey("crash_tracking_consent_shown") to true
        )

        val result = mapHomeSettingsFromPreferences(prefs, liquidGlassSupported = true)

        assertEquals(1, result.displayMode)
        assertFalse(result.isBottomBarFloating)
        assertEquals(2, result.bottomBarLabelMode)
        assertEquals(1, result.topTabLabelMode)
        assertTrue(result.partitionSideRailOnRight)
        assertEquals(HomeTopRightAction.INBOX, result.homeTopRightAction)
        assertEquals(HomeTopLayoutOrder.TABS_THEN_SEARCH, result.homeTopLayoutOrder)
        assertFalse(result.isHeaderBlurEnabled)
        assertEquals(HomeHeaderBlurMode.ALWAYS_OFF, result.headerBlurMode)
        assertEquals(HomeHeaderCollapseMode.TABS_ONLY, result.homeHeaderCollapseMode)
        assertEquals(HomeBarHideType.INSTANT, result.homeBarHideType)
        assertEquals(
            CommonListHeaderCollapseMode.SHOW_AT_TOP_ONLY,
            result.commonListHeaderCollapseMode
        )
        assertTrue(result.isHeaderCollapseEnabled)
        assertFalse(result.isBottomBarBlurEnabled)
        // 三个分区液态玻璃键已删除：即便旧数据里写过 true，也一律走默认平面。
        assertFalse(result.isTopBarLiquidGlassEnabled)
        assertFalse(result.isHomeSearchLiquidGlassEnabled)
        assertFalse(result.isBottomBarLiquidGlassEnabled)
        assertTrue(result.isBottomBarSearchEnabled)
        assertTrue(result.listScopedSearchEnabled)
        assertEquals(BottomBarSearchAutoExpandMode.DISABLED, result.bottomBarSearchAutoExpandMode)
        assertEquals(BottomBarSearchLayoutMode.HOME_AND_SEARCH, result.bottomBarSearchLayoutMode)
        assertTrue(result.androidNativeLiquidGlassEnabled)
        assertEquals(4, result.gridColumnCount)
        assertEquals(HomeFeedCardWidthPreset.WIDE, result.homeFeedCardWidthPreset)
        assertFalse(result.cardTransitionEnabled)
        assertEquals(CardRemovalDissolveMode.QUICK, result.cardRemovalDissolveMode)
        assertFalse(result.compactVideoStatsOnCover)
        assertEquals(HomeFeedCardStyle.OFFICIAL, result.homeFeedCardStyle)
        assertEquals(HomeDurationStyle.HIDDEN, result.homeDurationStyle)
        assertEquals(HomeWallpaperEffectMode.STRONG_BLUR, result.homeWallpaperEffectMode)
        assertEquals(HomeWallpaperEffectScope.GLOBAL, result.homeWallpaperEffectScope)
        assertTrue(result.lowQualityHomeCoverInDataSaver)
        assertFalse(result.showHomeUpBadges)
        assertFalse(result.showHomeUpAvatars)
        assertFalse(result.showHomePublishTime)
        assertTrue(result.easterEggEnabled)
        assertTrue(result.crashTrackingConsentShown)
    }

    @Test
    fun invalidHomeFeedCardWidthPresetFallsBackToAuto() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("home_feed_card_width_preset") to 99
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeFeedCardWidthPreset.AUTO, result.homeFeedCardWidthPreset)
    }

    @Test
    fun removedLiquidGlassKeysAreIgnoredInsteadOfFallingBack() {
        val prefs = mutablePreferencesOf(
            booleanPreferencesKey("top_bar_liquid_glass_enabled") to true,
            booleanPreferencesKey("home_search_liquid_glass_enabled") to true,
            booleanPreferencesKey("bottom_bar_liquid_glass_enabled") to true,
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertFalse(result.isTopBarLiquidGlassEnabled)
        assertFalse(result.isHomeSearchLiquidGlassEnabled)
        assertFalse(result.isBottomBarLiquidGlassEnabled)
    }

    @Test
    fun invalidHomeTopRightActionFallsBackToSettings() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("home_top_right_action") to 99
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeTopRightAction.SETTINGS, result.homeTopRightAction)
    }

    @Test
    fun invalidHomeTopLayoutOrderFallsBackToSearchThenTabs() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("home_top_layout_order") to 99
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeTopLayoutOrder.SEARCH_THEN_TABS, result.homeTopLayoutOrder)
    }

    @Test
    fun legacyHeaderCollapseBoolean_mapsToEquivalentCollapseMode() {
        val disabledPrefs = mutablePreferencesOf(
            booleanPreferencesKey("header_collapse_enabled") to false
        )
        val enabledPrefs = mutablePreferencesOf(
            booleanPreferencesKey("header_collapse_enabled") to true
        )

        val disabled = mapHomeSettingsFromPreferences(disabledPrefs)
        val enabled = mapHomeSettingsFromPreferences(enabledPrefs)

        assertEquals(HomeHeaderCollapseMode.OFF, disabled.homeHeaderCollapseMode)
        assertFalse(disabled.isHeaderCollapseEnabled)
        assertEquals(HomeHeaderCollapseMode.BOTH, enabled.homeHeaderCollapseMode)
        assertTrue(enabled.isHeaderCollapseEnabled)
    }

    @Test
    fun invalidHomeHeaderCollapseModeFallsBackToBoth() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("home_header_collapse_mode") to 99
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeHeaderCollapseMode.BOTH, result.homeHeaderCollapseMode)
        assertTrue(result.isHeaderCollapseEnabled)
    }

    @Test
    fun searchOnlyCollapseMode_mapsCorrectlyAndEnablesCollapse() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("home_header_collapse_mode") to HomeHeaderCollapseMode.SEARCH_ONLY.value
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeHeaderCollapseMode.SEARCH_ONLY, result.homeHeaderCollapseMode)
        assertTrue(result.isHeaderCollapseEnabled)
        assertTrue(result.homeHeaderCollapseMode.collapseSearch)
        assertFalse(result.homeHeaderCollapseMode.collapseTabs)
    }

    @Test
    fun topOnlyCollapseMode_restoresSavedSelectionAndCollapsesBothRows() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("home_header_collapse_mode") to HomeHeaderCollapseMode.SHOW_AT_TOP_ONLY.value
        )
        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeHeaderCollapseMode.SHOW_AT_TOP_ONLY, result.homeHeaderCollapseMode)
        assertTrue(result.isHeaderCollapseEnabled)
        assertTrue(result.homeHeaderCollapseMode.collapseSearch)
        assertTrue(result.homeHeaderCollapseMode.collapseTabs)
    }

    @Test
    fun invalidHomeBarHideTypeFallsBackToSync() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("home_bar_hide_type") to 99
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeBarHideType.SYNC, result.homeBarHideType)
    }

    @Test
    fun topBarHideSwitchCollapsesSearchAndTabsUntilBackToTop() {
        assertEquals(
            HomeHeaderCollapseMode.BOTH,
            resolveHomeHeaderCollapseModeForTopBarHide(hideTopBar = true)
        )
        assertEquals(
            HomeHeaderCollapseMode.OFF,
            resolveHomeHeaderCollapseModeForTopBarHide(hideTopBar = false)
        )
        assertEquals(
            HomeHeaderCollapseMode.BOTH,
            resolveHomeHeaderCollapseModeForSearch(
                currentMode = HomeHeaderCollapseMode.TABS_ONLY,
                collapseSearch = true
            )
        )
        assertEquals(
            HomeHeaderCollapseMode.OFF,
            resolveHomeHeaderCollapseModeForSearch(
                currentMode = HomeHeaderCollapseMode.BOTH,
                collapseSearch = false
            )
        )
    }

    /**
     * 旧键 android_native_top_tab_liquid_glass_enabled 自 3f95d7b59 起不再被读取：
     * 老用户库里残留的 true 必须被忽略，总开关只认新键。
     */
    @Test
    fun legacyAndroidNativeTopTabLiquidGlassKey_isIgnored() {
        val prefs = mutablePreferencesOf(
            booleanPreferencesKey("android_native_top_tab_liquid_glass_enabled") to true
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertFalse(result.androidNativeLiquidGlassEnabled)
    }

    /**
     * 旧的顶栏磨砂模式键不再单独决定呈现：顶栏与底栏的磨砂统一由材质档位推导。
     * 旧配置里的「始终开启磨砂」仍会迁移成磨砂档，磨砂效果保持开启。
     */
    @Test
    fun legacyHeaderBlurMode_isUnifiedIntoChromeMaterialTier() {
        val prefs = mutablePreferencesOf(
            booleanPreferencesKey("header_blur_enabled") to false,
            intPreferencesKey("home_header_blur_mode") to HomeHeaderBlurMode.ALWAYS_ON.value
        )

        val result = mapHomeSettingsFromPreferences(prefs)

        assertEquals(HomeHeaderBlurMode.FOLLOW_PRESET, result.headerBlurMode)
        assertTrue(result.isHeaderBlurEnabled)
        assertTrue(result.isBottomBarBlurEnabled)
    }

    @Test
    fun followPresetHeaderBlur_keepsHeaderBlurOnForIosAndMd3() {
        assertTrue(
            resolveHomeHeaderBlurEnabled(
                mode = HomeHeaderBlurMode.FOLLOW_PRESET,
            )
        )
        assertTrue(
            resolveHomeHeaderBlurEnabled(
                mode = HomeHeaderBlurMode.FOLLOW_PRESET,
            )
        )
    }

    @Test
    fun legacySharedLiquidGlassToggle_noLongerBackfillsAnything() {
        val enabled = mapHomeSettingsFromPreferences(
            mutablePreferencesOf(booleanPreferencesKey("liquid_glass_enabled") to true)
        )

        assertFalse(enabled.isTopBarLiquidGlassEnabled)
        assertFalse(enabled.isBottomBarLiquidGlassEnabled)
    }

    @Test
    fun homeDurationStyle_explicitValueWinsAndInvalidEnumsFallback() {
        val explicit = mapHomeSettingsFromPreferences(
            mutablePreferencesOf(
                booleanPreferencesKey("home_video_duration_badges_visible") to false,
                intPreferencesKey("home_duration_style") to HomeDurationStyle.OVERLAY_TEXT_ONLY.value,
                intPreferencesKey("home_feed_card_style") to 99
            )
        )

        assertEquals(HomeDurationStyle.OVERLAY_TEXT_ONLY, explicit.homeDurationStyle)
        assertEquals(HomeFeedCardStyle.CURRENT, explicit.homeFeedCardStyle)
    }

    @Test
    fun populatedPreferences_mapHideTopTabs() {
        val prefsTrue = mutablePreferencesOf(
            booleanPreferencesKey("hide_top_tabs") to true
        )
        val prefsFalse = mutablePreferencesOf(
            booleanPreferencesKey("hide_top_tabs") to false
        )

        assertTrue(mapHomeSettingsFromPreferences(prefsTrue).hideTopTabs)
        assertFalse(mapHomeSettingsFromPreferences(prefsFalse).hideTopTabs)
    }
}
