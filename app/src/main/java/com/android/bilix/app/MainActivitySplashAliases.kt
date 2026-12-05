package com.android.bilix.app

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

internal const val EXTRA_LAUNCHER_COMPONENT = "com.android.bilix.app.extra.LAUNCHER_COMPONENT"

internal fun resolveSplashThemeResIdForActivityClassName(className: String?): Int {
    val themePrefix = "com.android.bilix.app.MainActivitySplashBiliPaiTheme"
    if (className?.startsWith(themePrefix) == true) {
        return biliPaiThemeSplashThemes[className.removePrefix(themePrefix).toInt()]
    }
    return when (className) {
        "com.android.bilix.app.MainActivitySplashBlueSnowMaid" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaid
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidAnnouncement" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidAnnouncement
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidAnnouncementLight" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidAnnouncementLight
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidAnnouncementDark" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidAnnouncementDark
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidFront" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidFront
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidLight" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidLight
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidDark" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidDark
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidFrontLight" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidFrontLight
        "com.android.bilix.app.MainActivitySplashBlueSnowMaidFrontDark" -> R.style.Theme_PureBiliBili_Splash_BlueSnowMaidFrontDark
        "com.android.bilix.app.MainActivitySplashIcon3D" -> R.style.Theme_PureBiliBili_Splash_Icon3D
        "com.android.bilix.app.MainActivitySplashIcon3DLight" -> R.style.Theme_PureBiliBili_Splash_Icon3DLight
        "com.android.bilix.app.MainActivitySplashIcon3DDark" -> R.style.Theme_PureBiliBili_Splash_Icon3DDark
        "com.android.bilix.app.MainActivitySplashBiliPai" -> R.style.Theme_PureBiliBili_Splash_BiliPai
        "com.android.bilix.app.MainActivitySplashBiliPaiPink" -> R.style.Theme_PureBiliBili_Splash_BiliPaiPink
        "com.android.bilix.app.MainActivitySplashBiliPaiWhite" -> R.style.Theme_PureBiliBili_Splash_BiliPaiWhite
        "com.android.bilix.app.MainActivitySplashBiliPaiMonet" -> R.style.Theme_PureBiliBili_Splash_BiliPaiMonet
        "com.android.bilix.app.MainActivitySplashNoIcon" -> R.style.Theme_PureBiliBili_Splash_NoIcon
        else -> 0
    }
}

@Suppress("DEPRECATION")
internal fun resolveForwardedLauncherActivityInfo(context: Context, launchIntent: Intent?): ActivityInfo? {
    val component = launchIntent?.getStringExtra(EXTRA_LAUNCHER_COMPONENT)
        ?.let(ComponentName::unflattenFromString)
        ?: return null
    if (component.packageName != context.packageName) return null
    // An icon can be changed while the host is alive, disabling its original alias.
    val info = runCatching {
        context.packageManager.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)
    }.getOrNull() ?: return null
    return info.takeIf {
        resolveSplashThemeResIdForActivityClassName(it.targetActivity ?: it.name) != 0
    }
}

/**
 * Retains the launcher's themed system splash, but never draws a second activity UI.
 * MainActivity alone owns Compose, navigation, playback and home-data preloading.
 */
abstract class MainActivityLauncherEntry : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { true }
        startActivity(Intent(intent).apply {
            putExtra(
                EXTRA_LAUNCHER_COMPONENT,
                (intent.component ?: componentName).flattenToString()
            )
            setClass(this@MainActivityLauncherEntry, MainActivity::class.java)
        })
        finish()
    }
}

class MainActivitySplashBlueSnowMaid : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidAnnouncement : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidAnnouncementLight : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidAnnouncementDark : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidFront : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidLight : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidDark : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidFrontLight : MainActivityLauncherEntry()
class MainActivitySplashBlueSnowMaidFrontDark : MainActivityLauncherEntry()
class MainActivitySplashIcon3D : MainActivityLauncherEntry()
class MainActivitySplashIcon3DLight : MainActivityLauncherEntry()
class MainActivitySplashIcon3DDark : MainActivityLauncherEntry()
class MainActivitySplashBiliPai : MainActivityLauncherEntry()
class MainActivitySplashBiliPaiPink : MainActivityLauncherEntry()
class MainActivitySplashBiliPaiWhite : MainActivityLauncherEntry()
class MainActivitySplashBiliPaiMonet : MainActivityLauncherEntry()
class MainActivitySplashNoIcon : MainActivityLauncherEntry()
