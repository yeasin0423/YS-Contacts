package com.ys.contacts.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore by preferencesDataStore(name = "ys_contacts_settings")

enum class ThemeMode(val value: Int, val label: String) {
    System(0, "Follow system"),
    Light(1, "Light"),
    Dark(2, "Dark");

    companion object {
        fun from(value: Int): ThemeMode = entries.firstOrNull { it.value == value } ?: System
    }
}

data class AppSettings(
    val themeMode: Int = ThemeMode.System.value,
    val accentIndex: Int = 0,
    val useSystemAccent: Boolean = true,
    /** 0 = first name, 1 = last name. */
    val sortOrder: Int = 0,
    /** 0 = first name first, 1 = last name first. */
    val displayOrder: Int = 0,
    val phoneticName: Boolean = false,
    /** AccountKey.stableKey, or null for every account. */
    val accountFilter: String? = null,
    /** AccountKey.stableKey used for new contacts unless the account picker says otherwise. */
    val defaultAccount: String? = null,
)

/**
 * Display and appearance preferences. Contacts themselves never live here:
 * the platform ContactsContract provider is the only address book, so a
 * contact created in another app appears here and vice versa.
 */
class SettingsRepository(context: Context) {
    private val app = context.applicationContext

    val settings: Flow<AppSettings> = app.settingsStore.data
        .catch { e -> if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e }
        .map { p ->
            AppSettings(
                themeMode = p[THEME_MODE] ?: 0,
                accentIndex = p[ACCENT] ?: 0,
                useSystemAccent = p[SYSTEM_ACCENT] ?: true,
                sortOrder = p[SORT_ORDER] ?: 0,
                displayOrder = p[DISPLAY_ORDER] ?: 0,
                phoneticName = p[PHONETIC] ?: false,
                accountFilter = p[ACCOUNT_FILTER],
                defaultAccount = p[DEFAULT_ACCOUNT],
            )
        }

    suspend fun setThemeMode(value: Int) = app.settingsStore.edit { it[THEME_MODE] = value.coerceIn(0, 2) }
    suspend fun setAccent(index: Int) = app.settingsStore.edit { it[ACCENT] = index }
    suspend fun setUseSystemAccent(value: Boolean) = app.settingsStore.edit { it[SYSTEM_ACCENT] = value }
    suspend fun setSortOrder(value: Int) = app.settingsStore.edit { it[SORT_ORDER] = value }
    suspend fun setDisplayOrder(value: Int) = app.settingsStore.edit { it[DISPLAY_ORDER] = value }
    suspend fun setPhonetic(value: Boolean) = app.settingsStore.edit { it[PHONETIC] = value }
    suspend fun setAccountFilter(key: String?) = app.settingsStore.edit {
        if (key == null) it.remove(ACCOUNT_FILTER) else it[ACCOUNT_FILTER] = key
    }
    suspend fun setDefaultAccount(key: String?) = app.settingsStore.edit {
        if (key == null) it.remove(DEFAULT_ACCOUNT) else it[DEFAULT_ACCOUNT] = key
    }

    private companion object {
        val THEME_MODE = intPreferencesKey("theme_mode")
        val ACCENT = intPreferencesKey("accent_index")
        val SYSTEM_ACCENT = booleanPreferencesKey("use_system_accent")
        val SORT_ORDER = intPreferencesKey("sort_order")
        val DISPLAY_ORDER = intPreferencesKey("display_order")
        val PHONETIC = booleanPreferencesKey("phonetic_name")
        val ACCOUNT_FILTER = stringPreferencesKey("account_filter")
        val DEFAULT_ACCOUNT = stringPreferencesKey("default_account")
    }
}
