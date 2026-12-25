package com.droply.app.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.droply.app.domain.model.ThemeMode
import com.droply.app.domain.model.ViewMode
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val Context.droplyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "droply_preferences"
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String = "ar",
    val viewMode: ViewMode = ViewMode.MASONRY,
    val fontScale: Float = 1.0f,
    val directLinkOpen: Boolean = true,
    val autoArchiveLinks: Boolean = true,
    val autoArchiveWifiOnly: Boolean = false,
    val autoPurgeReadDays: Int = 0,
    val vaultPinHash: String = "",
    val biometricEnabled: Boolean = false,
    val blockVaultScreenshots: Boolean = true
)

class UserPreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.droplyDataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val DIRECT_LINK_OPEN = booleanPreferencesKey("direct_link_open")
        val AUTO_ARCHIVE_LINKS = booleanPreferencesKey("auto_archive_links")
        val AUTO_ARCHIVE_WIFI_ONLY = booleanPreferencesKey("auto_archive_wifi_only")
        val AUTO_PURGE_READ_DAYS = intPreferencesKey("auto_purge_read_days")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BLOCK_VAULT_SCREENSHOTS = booleanPreferencesKey("block_vault_screenshots")
    }

    private val safePreferencesFlow: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val onboardingCompleted: StateFlow<Boolean?> = safePreferencesFlow
        .map { prefs -> prefs[Keys.ONBOARDING_COMPLETED] ?: false }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    val preferences: Flow<UserPreferences> = safePreferencesFlow.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "ar",
            viewMode = ViewMode.fromName(prefs[Keys.VIEW_MODE]),
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            directLinkOpen = prefs[Keys.DIRECT_LINK_OPEN] ?: true,
            autoArchiveLinks = prefs[Keys.AUTO_ARCHIVE_LINKS] ?: true,
            autoArchiveWifiOnly = prefs[Keys.AUTO_ARCHIVE_WIFI_ONLY] ?: false,
            autoPurgeReadDays = prefs[Keys.AUTO_PURGE_READ_DAYS] ?: 0,
            vaultPinHash = prefs[Keys.VAULT_PIN_HASH] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            blockVaultScreenshots = prefs[Keys.BLOCK_VAULT_SCREENSHOTS] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }.map { Unit }

    suspend fun setThemeMode(mode: ThemeMode): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }.map { Unit }

    suspend fun setLanguageCode(code: String): Result<Unit> = runCatching {
        val normalized = if (code.startsWith("en", ignoreCase = true)) "en" else "ar"
        dataStore.edit { it[Keys.LANGUAGE_CODE] = normalized }
    }.map { Unit }

    suspend fun setViewMode(mode: ViewMode): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }.map { Unit }

    suspend fun setFontScale(scale: Float): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.3f) }
    }.map { Unit }

    suspend fun setDirectLinkOpen(enabled: Boolean): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.DIRECT_LINK_OPEN] = enabled }
    }.map { Unit }

    suspend fun setAutoArchiveLinks(enabled: Boolean): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.AUTO_ARCHIVE_LINKS] = enabled }
    }.map { Unit }

    suspend fun setAutoArchiveWifiOnly(enabled: Boolean): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.AUTO_ARCHIVE_WIFI_ONLY] = enabled }
    }.map { Unit }

    suspend fun setAutoPurgeReadDays(days: Int): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.AUTO_PURGE_READ_DAYS] = if (days > 0) 30 else 0 }
    }.map { Unit }

    suspend fun setVaultPinHash(hash: String): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.VAULT_PIN_HASH] = hash }
    }.map { Unit }

    suspend fun setBiometricEnabled(enabled: Boolean): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }.map { Unit }

    suspend fun setBlockVaultScreenshots(blocked: Boolean): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.BLOCK_VAULT_SCREENSHOTS] = blocked }
    }.map { Unit }
}
