package com.android.bilix.app.feature.settings.webdav

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.bilix.app.core.util.Logger
import com.android.bilix.app.feature.settings.backup.AppBackupScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.webDavBackupDataStore by preferencesDataStore(name = "webdav_backup_prefs")

private const val TAG = "WebDavBackupStore"

/**
 * 备份范围用 AppBackupScope.id（稳定标识）落盘，避免枚举常量改名后静默丢项；
 * 读取时兼容早期按枚举名写入的数据。
 */
private fun encodeBackupScopes(scopes: Set<AppBackupScope>): String =
    scopes.joinToString(",") { it.id }

private fun decodeBackupScopes(raw: String?): Set<AppBackupScope> {
    if (raw == null) return AppBackupScope.entries.toSet()
    val tokens = raw.split(",").map(String::trim).filter(String::isNotEmpty)
    if (tokens.isEmpty()) return AppBackupScope.entries.toSet()
    val matched = tokens.mapNotNull { token ->
        AppBackupScope.entries.firstOrNull { it.id == token || it.name == token }
    }
    if (matched.size == tokens.size) return matched.toSet()
    if (matched.isNotEmpty()) {
        Logger.w(TAG, "部分备份范围无法解析：$raw")
        return matched.toSet()
    }
    // 键存在但完全无法解析时不静默扩大范围，回退到不含个人数据的范围。
    Logger.w(TAG, "备份范围无法解析，回退为设置+插件：$raw")
    return setOf(AppBackupScope.SETTINGS, AppBackupScope.PLUGINS)
}

data class WebDavBackupConfig(
    val baseUrl: String = "",
    val username: String = "",
    val password: String = "",
    val remoteDir: String = DEFAULT_WEBDAV_REMOTE_DIR,
    val enabled: Boolean = false,
    val maxRemoteBackups: Int = DEFAULT_WEBDAV_MAX_REMOTE_BACKUPS,
)

object WebDavBackupStore {
    private val KEY_BASE_URL = stringPreferencesKey("webdav_base_url")
    private val KEY_USERNAME = stringPreferencesKey("webdav_username")
    private val KEY_PASSWORD = stringPreferencesKey("webdav_password")
    private val KEY_REMOTE_DIR = stringPreferencesKey("webdav_remote_dir")
    private val KEY_ENABLED = booleanPreferencesKey("webdav_enabled")
    private val KEY_MAX_REMOTE_BACKUPS = intPreferencesKey("webdav_max_remote_backups")
    private val KEY_SCOPES = stringPreferencesKey("webdav_backup_scopes")

    fun getScopes(context: Context): Flow<Set<AppBackupScope>> =
        context.webDavBackupDataStore.data.map { prefs -> decodeBackupScopes(prefs[KEY_SCOPES]) }

    suspend fun setScopes(context: Context, scopes: Set<AppBackupScope>) {
        context.webDavBackupDataStore.edit { prefs -> prefs[KEY_SCOPES] = encodeBackupScopes(scopes) }
    }

    fun getConfig(context: Context): Flow<WebDavBackupConfig> {
        return context.webDavBackupDataStore.data.map { prefs ->
            WebDavBackupConfig(
                baseUrl = normalizeWebDavBaseUrl(prefs[KEY_BASE_URL] ?: ""),
                username = prefs[KEY_USERNAME] ?: "",
                password = prefs[KEY_PASSWORD] ?: "",
                remoteDir = normalizeWebDavRemoteDir(prefs[KEY_REMOTE_DIR] ?: DEFAULT_WEBDAV_REMOTE_DIR),
                enabled = prefs[KEY_ENABLED] ?: false,
                maxRemoteBackups = (prefs[KEY_MAX_REMOTE_BACKUPS] ?: DEFAULT_WEBDAV_MAX_REMOTE_BACKUPS).coerceIn(0, 100),
            )
        }
    }

    suspend fun setConfig(context: Context, config: WebDavBackupConfig) {
        context.webDavBackupDataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = normalizeWebDavBaseUrl(config.baseUrl)
            prefs[KEY_USERNAME] = config.username.trim()
            prefs[KEY_PASSWORD] = config.password
            prefs[KEY_REMOTE_DIR] = normalizeWebDavRemoteDir(config.remoteDir)
            prefs[KEY_ENABLED] = config.enabled
            prefs[KEY_MAX_REMOTE_BACKUPS] = config.maxRemoteBackups.coerceIn(0, 100)
        }
    }

    suspend fun setEnabled(context: Context, enabled: Boolean) {
        context.webDavBackupDataStore.edit { prefs ->
            prefs[KEY_ENABLED] = enabled
        }
    }

    suspend fun setMaxRemoteBackups(context: Context, maxRemoteBackups: Int) {
        context.webDavBackupDataStore.edit { prefs ->
            prefs[KEY_MAX_REMOTE_BACKUPS] = maxRemoteBackups.coerceIn(0, 100)
        }
    }
}
