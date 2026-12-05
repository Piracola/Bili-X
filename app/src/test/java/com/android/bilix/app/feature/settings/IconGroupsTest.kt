package com.android.bilix.app.feature.settings

import com.android.bilix.app.R
import com.android.bilix.app.core.store.allManagedAppIconLauncherAliases
import com.android.bilix.app.core.store.normalizeAppIconKey
import com.android.bilix.app.core.store.resolveAppIconLauncherAlias
import com.android.bilix.app.core.store.AppIconAppearance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IconGroupsTest {

    @Test
    fun selectableIconsResolveToDistinctManagedLauncherEntries() {
        val keys = getIconGroups().flatMap { it.icons }.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        val managed = allManagedAppIconLauncherAliases("com.android.bilix.app")
        for (splashVisible in listOf(false, true)) {
            val aliases = keys.map { key ->
                assertEquals(key, normalizeAppIconKey(key))
                resolveAppIconLauncherAlias("com.android.bilix.app", key, splashIconVisible = splashVisible)
            }
            assertEquals(keys.size, aliases.toSet().size)
            assertTrue(aliases.all { it in managed })
        }
    }

    @Test
    fun resolveIconOptionPreviewRes_usesUnifiedAppearanceForMaidAndPlayWindow() {
        assertEquals(
            R.mipmap.ic_launcher_blue_snow_maid_dark_round,
            resolveIconOptionPreviewRes("icon_blue_snow_maid", AppIconAppearance.DARK)
        )
        assertEquals(
            R.mipmap.ic_launcher_blue_snow_maid_front_light_round,
            resolveIconOptionPreviewRes("icon_blue_snow_maid_front", AppIconAppearance.LIGHT)
        )
        assertEquals(
            R.mipmap.ic_launcher_blue_snow_maid_announcement_dark_round,
            resolveIconOptionPreviewRes("icon_blue_snow_maid_announcement", AppIconAppearance.DARK)
        )
        assertEquals(
            R.mipmap.ic_launcher_3d_light_round,
            resolveIconOptionPreviewRes("icon_3d", AppIconAppearance.LIGHT)
        )
        assertEquals(
            R.mipmap.ic_launcher_3d_dark_round,
            resolveIconOptionPreviewRes("icon_3d", AppIconAppearance.DARK)
        )
        assertEquals(
            R.mipmap.ic_launcher_bilipai_round,
            resolveIconOptionPreviewRes("icon_bilipai", AppIconAppearance.DARK)
        )
    }
}
