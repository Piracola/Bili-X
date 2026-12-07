package com.android.bilix.app.feature.settings.share

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.util.DisplayMetrics
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.Preferences
import com.android.bilix.app.BuildConfig
import com.android.bilix.app.core.store.KEY_THEME_SELECTION
import com.android.bilix.app.core.store.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.time.Instant

internal const val DEFAULT_SETTINGS_SHARE_PROFILE_NAME = "BiliPai 设置分享"
private const val DEFAULT_PROFILE_ASSET = "default_settings_profile.json"
private const val DEFAULT_PROFILE_PREFS = "settings_profile_defaults"
private const val DEFAULT_PROFILE_APPLIED_KEY = "bundled_default_applied_v1"
private val PRIVATE_DEFAULT_PROFILE_KEYS = setOf("home_wallpaper_uri")

/**
 * 启动期迁移会抢在首启档案之前写进设置库的键：
 * - theme_selection_v1：ThemeSelectionStore.ensureThemeSelectionMigrated（组合期首次读主题即写）
 * - listen_video_bottom_tab_migration_complete：NavigationSettingsStore.ensureListenVideoBottomTabMigration
 * - recommend_keep_old_content：ContentDisplayPreferences.keepRecommend（onStart 里补写一次）
 * - update_highlights_last_version / update_highlights_pending_ids / update_highlights_handled_ids：
 *   UpdateHighlightsStore.prepare（UpdateHighlightsHost 首帧组合时无条件跑一次）
 * 只有这些键时仍按全新安装处理；出现任何其它键都说明用户已经改过设置，档案必须整体跳过。
 * 新增启动期写库者时必须同步这里，并扩 BundledDefaultFreshStoreTest 的漂移守卫。
 */
private val STARTUP_MIGRATION_KEYS = setOf(
    KEY_THEME_SELECTION.name,
    "listen_video_bottom_tab_migration_complete",
    "recommend_keep_old_content",
    "update_highlights_last_version",
    "update_highlights_pending_ids",
    "update_highlights_handled_ids",
)

/**
 * 全新安装判定，必须在写入档案的同一个 DataStore 事务里调用：
 * 存储里的每个键都要是启动期迁移键；迁移键若与档案同键，值必须与档案一致
 * （主题迁移在新装时写 MATERIAL3，与档案相同；被改成别的值就说明用户选过）。
 */
internal fun isFreshSettingsStore(
    preferences: Preferences,
    profileSettings: Map<String, JsonElement>,
): Boolean = preferences.asMap().entries.all { (key, value) ->
    if (key.name !in STARTUP_MIGRATION_KEYS) return@all false
    val profileValue = profileSettings[key.name] ?: return@all true
    profileValue is JsonPrimitive && profileValue.content == value.toString()
}

interface SettingsShareServiceContract {
    suspend fun exportToUri(
        uri: Uri,
        profileName: String = DEFAULT_SETTINGS_SHARE_PROFILE_NAME,
        includeDeviceDebug: Boolean = true,
    ): Result<SettingsShareExportArtifact>

    suspend fun createShareUri(
        profileName: String = DEFAULT_SETTINGS_SHARE_PROFILE_NAME,
        includeDeviceDebug: Boolean = true,
    ): Result<Uri>

    suspend fun readImportSession(uri: Uri): Result<SettingsShareImportSession>

    suspend fun applyImport(session: SettingsShareImportSession): Result<SettingsShareApplyResult>

    suspend fun listSavedProfiles(): Result<List<SavedSettingsProfile>> = Result.success(emptyList())

    suspend fun saveCurrentProfile(name: String): Result<SavedSettingsProfile> =
        Result.failure(UnsupportedOperationException("保存配置不可用"))

    suspend fun restoreSavedProfile(profile: SavedSettingsProfile): Result<SettingsShareApplyResult> =
        Result.failure(UnsupportedOperationException("恢复配置不可用"))
}

class SettingsShareService(
    private val context: Context,
    /** 内置档案来源；测试可替换，避免依赖 assets。 */
    private val bundledProfileJson: () -> String = {
        context.assets.open(DEFAULT_PROFILE_ASSET).use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        }
    },
) : SettingsShareServiceContract {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val savedProfilesDirectory: File
        get() = File(context.filesDir, "settings-profiles")

    companion object {
        /**
         * 同步标记检查，供 Application 启动路径判断是否需要为首次运行同步应用内置默认值。
         * 标记已存在时启动路径可以直接跳过，不再进入 runBlocking/IO 派发。
         */
        fun hasBundledDefaultMarker(context: Context): Boolean =
            context.getSharedPreferences(DEFAULT_PROFILE_PREFS, Context.MODE_PRIVATE)
                .getBoolean(DEFAULT_PROFILE_APPLIED_KEY, false)
    }

    /** Applies the bundled profile once, only for a store that holds nothing but startup-migration keys. */
    suspend fun applyBundledDefaultIfNeeded(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val marker = context.getSharedPreferences(DEFAULT_PROFILE_PREFS, Context.MODE_PRIVATE)
            if (marker.getBoolean(DEFAULT_PROFILE_APPLIED_KEY, false)) return@runCatching false
            val profile = decodeProfile(bundledProfileJson())
            val settings = flattenSettingsShareSections(profile.sections)
                .filterKeys { it !in PRIVATE_DEFAULT_PROFILE_KEYS }
            // 资格判断与写入放在同一个事务里：启动期迁移可能抢在档案之前写键，
            // 用户也可能在窗口期内改了设置，两种情况都不能被晚到的档案覆盖。
            var freshInstall = false
            SettingsManager.applyShareableSettingsSnapshot(
                context = context,
                settings = settings,
                applyOnlyIf = { preferences ->
                    freshInstall = isFreshSettingsStore(preferences, settings)
                    freshInstall
                },
            )
            if (!freshInstall) {
                marker.edit().putBoolean(DEFAULT_PROFILE_APPLIED_KEY, true).apply()
                return@runCatching false
            }
            // 内置配置只应用于全新安装的设置库；同步播放器的影子缓存，避免设置页与首播行为不一致。
            SettingsManager.setClickToPlay(context, SettingsManager.getClickToPlay(context).first())
            SettingsManager.setAutoPlay(context, SettingsManager.getAutoPlay(context).first())
            SettingsManager.setResumePlaybackPromptEnabled(
                context, SettingsManager.getResumePlaybackPromptEnabled(context).first()
            )
            SettingsManager.setStopPlaybackOnExit(
                context, SettingsManager.getStopPlaybackOnExit(context).first()
            )
            SettingsManager.setBackgroundPlaybackEnabled(
                context, SettingsManager.getBackgroundPlaybackEnabled(context).first()
            )
            SettingsManager.setPlaybackCompletionBehavior(
                context, SettingsManager.getPlaybackCompletionBehavior(context).first()
            )
            SettingsManager.markHomeVisualDefaultsCurrent(context)
            marker.edit().putBoolean(DEFAULT_PROFILE_APPLIED_KEY, true).apply()
            true
        }
    }

    suspend fun createExportArtifact(
        profileName: String = DEFAULT_SETTINGS_SHARE_PROFILE_NAME,
        includeDeviceDebug: Boolean = true,
    ): SettingsShareExportArtifact = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val rawSettings = SettingsManager.exportShareableSettingsSnapshot(context)
        val definitions = SettingsManager.getShareableSettingsEntryDefinitions()
        val deviceDebug = if (includeDeviceDebug) {
            captureDeviceDebugInfo(context, rawSettings)
        } else {
            null
        }
        val profile = buildSettingsShareProfile(
            profileName = profileName,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAtIso = Instant.ofEpochMilli(now).toString(),
            rawSettings = rawSettings,
            definitions = definitions,
            deviceDebug = deviceDebug,
        )
        SettingsShareExportArtifact(
            fileName = buildSettingsShareFileName(
                appVersion = BuildConfig.VERSION_NAME,
                epochMs = now
            ),
            json = json.encodeToString(SettingsShareProfile.serializer(), profile),
            profile = profile
        )
    }

    override suspend fun exportToUri(
        uri: Uri,
        profileName: String,
        includeDeviceDebug: Boolean,
    ): Result<SettingsShareExportArtifact> = withContext(Dispatchers.IO) {
        runCatching {
            val artifact = createExportArtifact(
                profileName = profileName,
                includeDeviceDebug = includeDeviceDebug,
            )
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(artifact.json.toByteArray(Charsets.UTF_8))
            } ?: error("无法写入导出文件")
            artifact
        }
    }

    override suspend fun createShareUri(
        profileName: String,
        includeDeviceDebug: Boolean,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val artifact = createExportArtifact(
                profileName = profileName,
                includeDeviceDebug = includeDeviceDebug,
            )
            writeShareArtifactToCache(artifact)
        }
    }

    private fun writeShareArtifactToCache(artifact: SettingsShareExportArtifact): Uri {
        val shareDir = File(context.cacheDir, "logs/settings-share").apply { mkdirs() }
        val shareFile = File(shareDir, artifact.fileName)
        shareFile.writeText(artifact.json, Charsets.UTF_8)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile,
        )
    }

    private fun captureDeviceDebugInfo(
        context: Context,
        rawSettings: Map<String, kotlinx.serialization.json.JsonElement>,
    ): SettingsShareDeviceDebugInfo {
        val metrics: DisplayMetrics = context.resources.displayMetrics
        val config: Configuration = context.resources.configuration
        val (uiPresetValue, nativeVariantValue) = resolveDebugThemeValues(rawSettings)
        val nightMask = config.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return buildSettingsShareDeviceDebugInfo(
            androidSdkInt = Build.VERSION.SDK_INT,
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH.orEmpty()
            } else {
                ""
            },
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            product = Build.PRODUCT.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            displayId = Build.DISPLAY.orEmpty(),
            widthPixels = metrics.widthPixels,
            heightPixels = metrics.heightPixels,
            density = metrics.density,
            densityDpi = metrics.densityDpi,
            scaledDensity = metrics.scaledDensity,
            xdpi = metrics.xdpi,
            ydpi = metrics.ydpi,
            widthDp = config.screenWidthDp.toFloat(),
            heightDp = config.screenHeightDp.toFloat(),
            smallestWidthDp = config.smallestScreenWidthDp,
            fontScale = config.fontScale,
            uiModeNight = nightMask == Configuration.UI_MODE_NIGHT_YES,
            uiPresetValue = uiPresetValue,
            uiPresetName = resolveUiPresetNameFromValue(uiPresetValue),
            androidNativeVariantValue = nativeVariantValue,
            androidNativeVariantName = resolveAndroidNativeVariantNameFromValue(nativeVariantValue),
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE.toLong(),
        )
    }

    override suspend fun readImportSession(uri: Uri): Result<SettingsShareImportSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawJson = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("无法读取导入文件")
                val profile = decodeProfile(rawJson)
                // 旧格式文件在导入边界归一化为新键 theme_selection_v1，
                // 预览与回写都基于归一化后的 profile（旧键仅用于旧文件导入兼容）。
                val normalizedProfile = normalizeThemeSelectionForImport(profile.sections)
                    .let { sections ->
                        if (sections == profile.sections) profile else profile.copy(sections = sections)
                    }
                val preview = resolveSettingsShareImportPreview(
                    profile = normalizedProfile,
                    definitions = SettingsManager.getShareableSettingsEntryDefinitions()
                )
                SettingsShareImportSession(
                    profile = normalizedProfile,
                    preview = preview,
                    rawJson = rawJson
                )
            }
        }

    /** In-memory twin of [readImportSession] used by device transfer (no Uri involved). */
    suspend fun buildTransferImportSession(rawJson: String): Result<SettingsShareImportSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val profile = decodeProfile(rawJson)
                val normalizedProfile = normalizeThemeSelectionForImport(profile.sections)
                    .let { sections ->
                        if (sections == profile.sections) profile else profile.copy(sections = sections)
                    }
                SettingsShareImportSession(
                    profile = normalizedProfile,
                    preview = resolveSettingsShareImportPreview(
                        profile = normalizedProfile,
                        definitions = SettingsManager.getShareableSettingsEntryDefinitions()
                    ),
                    rawJson = rawJson
                )
            }
        }

    override suspend fun applyImport(session: SettingsShareImportSession): Result<SettingsShareApplyResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = flattenSettingsShareSections(session.profile.sections)
                SettingsManager.applyShareableSettingsSnapshot(
                    context = context,
                    settings = settings
                )
            }
        }

    override suspend fun listSavedProfiles(): Result<List<SavedSettingsProfile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                savedProfilesDirectory.listFiles()
                    .orEmpty()
                    .filter { it.isFile && it.extension == "json" }
                    .mapNotNull { file ->
                        runCatching {
                            val profile = decodeProfile(file.readText(Charsets.UTF_8))
                            SavedSettingsProfile(
                                name = profile.profileName,
                                fileName = file.name,
                                exportedAtIso = profile.exportedAtIso,
                            )
                        }.getOrNull()
                    }
                    .sortedByDescending { it.exportedAtIso }
            }
        }

    override suspend fun saveCurrentProfile(name: String): Result<SavedSettingsProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalizedName = name.trim().take(80).ifBlank { error("配置名不能为空") }
                val artifact = createExportArtifact(
                    profileName = normalizedName,
                    includeDeviceDebug = false,
                )
                val fileName = "${sanitizeProfileFileName(normalizedName)}-${System.currentTimeMillis()}.json"
                savedProfilesDirectory.mkdirs()
                File(savedProfilesDirectory, fileName).writeText(artifact.json, Charsets.UTF_8)
                SavedSettingsProfile(
                    name = normalizedName,
                    fileName = fileName,
                    exportedAtIso = artifact.profile.exportedAtIso,
                )
            }
        }

    override suspend fun restoreSavedProfile(
        profile: SavedSettingsProfile,
    ): Result<SettingsShareApplyResult> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(savedProfilesDirectory, profile.fileName)
            require(file.parentFile?.canonicalFile == savedProfilesDirectory.canonicalFile) {
                "无效的配置文件"
            }
            val saved = decodeProfile(file.readText(Charsets.UTF_8))
            SettingsManager.applyShareableSettingsSnapshot(
                context = context,
                settings = flattenSettingsShareSections(saved.sections),
            )
        }
    }

    private fun decodeProfile(rawJson: String): SettingsShareProfile {
        return json.decodeFromString(SettingsShareProfile.serializer(), rawJson)
    }

    private fun sanitizeProfileFileName(name: String): String = name
        .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
        .trim('_')
        .ifBlank { "profile" }
}
