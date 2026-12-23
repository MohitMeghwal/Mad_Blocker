package com.madblocker.utils

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.madblocker.data.model.LanguageMode
import com.madblocker.data.model.SponsorBlockCategory
import com.madblocker.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "madblocker_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val WAS_PROTECTED = booleanPreferencesKey("was_protected")
        val SPONSOR_BLOCK_CATEGORIES = stringSetPreferencesKey("sponsorblock_categories")
        val UPSTREAM_DNS = stringPreferencesKey("upstream_dns")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK)
    }

    val language: Flow<LanguageMode> = context.dataStore.data.map { prefs ->
        val code = prefs[Keys.LANGUAGE] ?: LanguageMode.ENGLISH.code
        LanguageMode.entries.firstOrNull { it.code == code } ?: LanguageMode.ENGLISH
    }

    val autoReconnect: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_RECONNECT] ?: false
    }

    val wasProtected: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.WAS_PROTECTED] ?: false
    }

    val upstreamDns: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.UPSTREAM_DNS] ?: "1.1.1.1"
    }

    val enabledSponsorCategories: Flow<Set<SponsorBlockCategory>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.SPONSOR_BLOCK_CATEGORIES]
        if (raw == null) {
            setOf(SponsorBlockCategory.SPONSOR, SponsorBlockCategory.SELF_PROMO)
        } else {
            raw.mapNotNull { key -> SponsorBlockCategory.entries.firstOrNull { it.apiKey == key } }
                .toSet()
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: LanguageMode) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setWasProtected(active: Boolean) {
        context.dataStore.edit { it[Keys.WAS_PROTECTED] = active }
    }

    suspend fun setSponsorCategoryEnabled(category: SponsorBlockCategory, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SPONSOR_BLOCK_CATEGORIES]
                ?: setOf(SponsorBlockCategory.SPONSOR.apiKey, SponsorBlockCategory.SELF_PROMO.apiKey)
            val updated = current.toMutableSet()
            if (enabled) updated.add(category.apiKey) else updated.remove(category.apiKey)
            prefs[Keys.SPONSOR_BLOCK_CATEGORIES] = updated
        }
    }

    suspend fun restoreDefaults() {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = ThemeMode.DARK.name
            prefs[Keys.LANGUAGE] = LanguageMode.ENGLISH.code
            prefs[Keys.AUTO_RECONNECT] = false
            prefs[Keys.UPSTREAM_DNS] = "1.1.1.1"
            prefs[Keys.SPONSOR_BLOCK_CATEGORIES] = setOf(
                SponsorBlockCategory.SPONSOR.apiKey,
                SponsorBlockCategory.SELF_PROMO.apiKey
            )
        }
    }
}
