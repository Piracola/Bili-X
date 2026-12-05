package com.android.bilix.app.core.store

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppIconAliasMappingTest {

    @Test
    fun retiredPaletteIconsUseBiliPaiAndKeepOldAliasesManaged() {
        val packageName = "com.android.bilix.app"
        val managed = allManagedAppIconLauncherAliases(packageName)
        for ((key, alias) in mapOf(
            "icon_bilipai_violet" to "MainActivityAliasBiliPaiViolet",
            "icon_bilipai_green" to "MainActivityAliasBiliPaiGreen",
            "icon_bilipai_ink" to "MainActivityAliasBiliPaiInk",
        )) {
            assertEquals("icon_bilipai", normalizeAppIconKey(key))
            for (splashVisible in listOf(false, true)) {
                val suffix = if (splashVisible) "" else "NoIcon"
                assertEquals(
                    "$packageName.MainActivityAliasBiliPai$suffix",
                    resolveAppIconLauncherAlias(packageName, key, splashIconVisible = splashVisible),
                )
                assertTrue("$packageName.$alias$suffix" in managed)
            }
        }
    }

    @Test
    fun resolveAppIconLauncherAlias_supportsCanonicalAndLegacyKeys() {
        val packageName = "com.android.bilix.app"

        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaid",
            resolveAppIconLauncherAlias(packageName, "icon_blue_snow_maid")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidFront",
            resolveAppIconLauncherAlias(packageName, "icon_blue_snow_maid_front")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncement",
            resolveAppIconLauncherAlias(packageName, "icon_blue_snow_maid_announcement")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBiliPai",
            resolveAppIconLauncherAlias(packageName, "icon_bilipai")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBiliPai",
            resolveAppIconLauncherAlias(packageName, "BiliPai")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBiliPaiPink",
            resolveAppIconLauncherAlias(packageName, "icon_bilipai_pink")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBiliPaiWhite",
            resolveAppIconLauncherAlias(packageName, "BiliPai White")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBiliPaiMonet",
            resolveAppIconLauncherAlias(packageName, "BiliPai Monet")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaid",
            resolveAppIconLauncherAlias(packageName, "icon_headphone")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaid",
            resolveAppIconLauncherAlias(packageName, "unknown")
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBiliPaiNoIcon",
            resolveAppIconLauncherAlias(packageName, "icon_bilipai", splashIconVisible = false)
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidNoIcon",
            resolveAppIconLauncherAlias(packageName, "unknown", splashIconVisible = false)
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidFrontNoIcon",
            resolveAppIconLauncherAlias(packageName, "icon_blue_snow_maid_front", splashIconVisible = false)
        )
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncementNoIcon",
            resolveAppIconLauncherAlias(packageName, "icon_blue_snow_maid_announcement", splashIconVisible = false)
        )
    }

    @Test
    fun resolveAppIconLauncherAlias_supportsFixedMaidAppearances() {
        val packageName = "com.android.bilix.app"

        assertEquals(
            "$packageName.MainActivityAliasBlueSnowMaidLight",
            resolveAppIconLauncherAlias(
                packageName,
                "icon_blue_snow_maid",
                appearance = AppIconAppearance.LIGHT
            )
        )
        assertEquals(
            "$packageName.MainActivityAliasBlueSnowMaidDarkNoIcon",
            resolveAppIconLauncherAlias(
                packageName,
                "icon_blue_snow_maid",
                splashIconVisible = false,
                appearance = AppIconAppearance.DARK
            )
        )
        assertEquals(
            "$packageName.MainActivityAliasBlueSnowMaidFrontDark",
            resolveAppIconLauncherAlias(
                packageName,
                "icon_blue_snow_maid_front",
                appearance = AppIconAppearance.DARK
            )
        )
        assertEquals(
            "$packageName.MainActivityAliasBlueSnowMaidFrontLightNoIcon",
            resolveAppIconLauncherAlias(
                packageName,
                "icon_blue_snow_maid_front",
                splashIconVisible = false,
                appearance = AppIconAppearance.LIGHT
            )
        )
        assertEquals(
            "$packageName.MainActivityAliasBlueSnowMaidAnnouncementLight",
            resolveAppIconLauncherAlias(
                packageName,
                "icon_blue_snow_maid_announcement",
                appearance = AppIconAppearance.LIGHT
            )
        )
        assertEquals(
            "$packageName.MainActivityAliasBlueSnowMaidAnnouncementDarkNoIcon",
            resolveAppIconLauncherAlias(
                packageName,
                "icon_blue_snow_maid_announcement",
                splashIconVisible = false,
                appearance = AppIconAppearance.DARK
            )
        )
    }

    @Test
    fun playWindowAppearanceSelectsItsLauncherWithAndWithoutSplashIcon() {
        val packageName = "com.android.bilix.app"
        val entries = listOf(
            Triple(AppIconAppearance.FOLLOW_SYSTEM, "MainActivityAlias3DLauncher", "MainActivityAlias3DNoIcon"),
            Triple(AppIconAppearance.LIGHT, "MainActivityAlias3DLight", "MainActivityAlias3DLightNoIcon"),
            Triple(AppIconAppearance.DARK, "MainActivityAlias3DDark", "MainActivityAlias3DDarkNoIcon"),
        )
        val managed = allManagedAppIconLauncherAliases(packageName)
        for ((appearance, withSplash, withoutSplash) in entries) {
            assertEquals("$packageName.$withSplash", resolveAppIconLauncherAlias(packageName, "icon_3d", appearance = appearance))
            assertEquals("$packageName.$withoutSplash", resolveAppIconLauncherAlias(packageName, "icon_3d", splashIconVisible = false, appearance = appearance))
            assertTrue("$packageName.$withSplash" in managed)
            assertTrue("$packageName.$withoutSplash" in managed)
        }
    }

    @Test
    fun resolveAppIconLauncherAlias_ignoresAppearanceForFixedPaletteIcons() {
        assertEquals(
            "com.android.bilix.app.MainActivityAliasBiliPai",
            resolveAppIconLauncherAlias(
                "com.android.bilix.app",
                "icon_bilipai",
                appearance = AppIconAppearance.DARK
            )
        )
    }

    @Test
    fun resolveAppIconLauncherAlias_keepsStableComponentNamespaceForDebugBuilds() {
        assertEquals(
            "com.android.bilix.app.MainActivityAlias3DLauncher",
            resolveAppIconLauncherAlias("com.android.bilix.app.debug", "icon_3d")
        )
    }

    @Test
    fun allManagedAppIconLauncherAliases_containsBiliPaiAndHeadphone_withoutRemovedAliases() {
        val aliases = allManagedAppIconLauncherAliases("com.android.bilix.app")
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaid"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidNoIcon"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncement"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncementNoIcon"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncementLight"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncementDarkNoIcon"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidFront"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidFrontNoIcon"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidLight"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidDarkNoIcon"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidFrontLightNoIcon"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBlueSnowMaidFrontDark"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBiliPai"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBiliPaiPink"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBiliPaiWhite"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBiliPaiMonet"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasHeadphone"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAlias3D"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAliasBiliPaiNoIcon"))
        assertTrue(aliases.contains("com.android.bilix.app.MainActivityAlias3DNoIcon"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasBlue"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasNeon"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasTelegramBlueCoin"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasPink"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasPurple"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasGreen"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasFlatMaterial"))
        kotlin.test.assertFalse(aliases.contains("com.android.bilix.app.MainActivityAliasRetro"))
    }
}
