package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "malaeb_live_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val PORTAL_URL = stringPreferencesKey("portal_url")
        val POPUP_SHIELD = booleanPreferencesKey("popup_shield_enabled")
        val STRICT_DOMAIN_LOCK = booleanPreferencesKey("strict_domain_lock")
        val AUTO_LANDSCAPE = booleanPreferencesKey("auto_landscape")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            AppSettings(
                portalUrl = prefs[Keys.PORTAL_URL]?.takeIf { it.isNotBlank() }
                    ?: AppSettings.DEFAULT_PORTAL_URL,
                popupShieldEnabled = prefs[Keys.POPUP_SHIELD] ?: true,
                strictDomainLock = prefs[Keys.STRICT_DOMAIN_LOCK] ?: false,
                autoLandscape = prefs[Keys.AUTO_LANDSCAPE] ?: true,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.id),
                lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L,
            )
        }

    suspend fun setPortalUrl(url: String) {
        context.settingsDataStore.edit { it[Keys.PORTAL_URL] = url.trim() }
    }

    suspend fun setPopupShield(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.POPUP_SHIELD] = enabled }
    }

    suspend fun setStrictDomainLock(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.STRICT_DOMAIN_LOCK] = enabled }
    }

    suspend fun setAutoLandscape(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_LANDSCAPE] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP] = timestamp }
    }
}
