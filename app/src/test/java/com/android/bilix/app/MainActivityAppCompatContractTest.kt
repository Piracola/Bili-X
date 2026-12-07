package com.android.bilix.app

import androidx.appcompat.app.AppCompatActivity
import kotlin.test.Test
import kotlin.test.assertTrue

class MainActivityAppCompatContractTest {

    @Test
    fun mainActivity_shouldExtendAppCompatActivity_forRuntimeLocaleUpdates() {
        assertTrue(
            AppCompatActivity::class.java.isAssignableFrom(MainActivity::class.java)
        )
    }

    @Test
    fun splashFlyout_shouldReuseLauncherIconForSelectedLauncherComponent() {
        mapOf(
            "com.android.bilix.app.MainActivityAliasBlueSnowMaid" to R.mipmap.ic_launcher_blue_snow_maid,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaid" to R.drawable.splash_icon_blue_snow_maid,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncement" to R.mipmap.ic_launcher_blue_snow_maid_announcement,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidAnnouncement" to R.drawable.splash_icon_blue_snow_maid_announcement,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncementLight" to R.mipmap.ic_launcher_blue_snow_maid_announcement_light,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidAnnouncementLight" to R.drawable.splash_icon_blue_snow_maid_announcement_light,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidAnnouncementDark" to R.mipmap.ic_launcher_blue_snow_maid_announcement_dark,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidAnnouncementDark" to R.drawable.splash_icon_blue_snow_maid_announcement_dark,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidFront" to R.mipmap.ic_launcher_blue_snow_maid_front,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidFront" to R.drawable.splash_icon_blue_snow_maid_front,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidLight" to R.mipmap.ic_launcher_blue_snow_maid_light,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidLight" to R.drawable.splash_icon_blue_snow_maid_light,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidDark" to R.mipmap.ic_launcher_blue_snow_maid_dark,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidDark" to R.drawable.splash_icon_blue_snow_maid_dark,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidFrontLight" to R.mipmap.ic_launcher_blue_snow_maid_front_light,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidFrontLight" to R.drawable.splash_icon_blue_snow_maid_front_light,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidFrontDark" to R.mipmap.ic_launcher_blue_snow_maid_front_dark,
            "com.android.bilix.app.MainActivitySplashBlueSnowMaidFrontDark" to R.drawable.splash_icon_blue_snow_maid_front_dark,
            "com.android.bilix.app.MainActivityAlias3DLauncher" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivitySplashIcon3D" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivityAliasBiliPai" to R.mipmap.ic_launcher_bilipai,
            "com.android.bilix.app.MainActivitySplashBiliPai" to R.mipmap.ic_launcher_bilipai,
            "com.android.bilix.app.MainActivityAliasBiliPaiPink" to R.mipmap.ic_launcher_bilipai_pink,
            "com.android.bilix.app.MainActivityAliasBiliPaiWhite" to R.mipmap.ic_launcher_bilipai_white,
            "com.android.bilix.app.MainActivityAliasBiliPaiMonet" to R.mipmap.ic_launcher_bilipai_monet,
            "com.android.bilix.app.MainActivitySplashBiliPaiMonet" to R.mipmap.splash_icon_bilipai_monet,
            "com.android.bilix.app.MainActivityAliasFlat" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivityAliasTelegramBlue" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivityAliasDark" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivityAliasYuki" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivityAliasAnime" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivityAliasHeadphone" to R.mipmap.ic_launcher_3d,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidNoIcon" to R.mipmap.ic_launcher_blue_snow_maid,
            "com.android.bilix.app.MainActivityAliasBlueSnowMaidFrontNoIcon" to R.mipmap.ic_launcher_blue_snow_maid_front,
            "com.android.bilix.app.MainActivityAlias3DNoIcon" to R.mipmap.ic_launcher_3d
        ).forEach { (className, iconResId) ->
            assertTrue(
                resolveSplashIconResIdForComponentClassName(className) == iconResId,
                "$className should resolve to the matching launcher mipmap"
            )
        }
    }
}
