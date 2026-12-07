package com.android.bilix.app.feature.settings

import com.android.bilix.app.navigation3.BiliPaiNavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsInformationArchitecturePolicyTest {
    @Test
    fun homeSearchResultNavigatesToDedicatedHomeSettingsPage() {
        val result = resolveSettingsSearchResults("推荐流卡片宽度").first {
            it.target == SettingsSearchTarget.HOME_FEED
        }

        assertEquals(BiliPaiNavKey.HomeSettings, resolveSettingsSearchNavigation(result))
    }

    @Test
    fun systemActionSearchResultsNavigateToTheirOwningCategory() {
        listOf(
            SettingsSearchTarget.OPEN_SOURCE_HOME,
            SettingsSearchTarget.CHECK_UPDATE,
            SettingsSearchTarget.TELEGRAM,
        ).forEach { target ->
            val result = SettingsSearchResult(
                target = target,
                title = target.name,
                subtitle = "",
                section = "",
            )

            assertEquals(
                BiliPaiNavKey.SettingsCategory(SettingsRootCategory.SYSTEM_ABOUT),
                resolveSettingsSearchNavigation(result),
            )
        }
    }
}
