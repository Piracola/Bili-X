package com.android.bilix.app.feature.settings

import java.io.File

internal fun resolveAppUpdateCacheDir(cacheDir: File): File = File(cacheDir, "app_update")
