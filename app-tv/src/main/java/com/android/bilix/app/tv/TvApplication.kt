package com.android.bilix.app.tv

import android.app.Application
import com.android.bilix.app.core.network.CoreNetworkConfig
import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.core.network.WbiKeyManager
import com.android.bilix.app.core.store.TokenManager

class TvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NetworkModule.init(this, CoreNetworkConfig(isPrivacyModeEnabled = { TvPreferences(it).privacyMode }))
        TokenManager.init(this)
        WbiKeyManager.restoreFromStorage(this)
    }
}
