package com.madblocker.repository

import com.madblocker.data.model.LanguageMode
import com.madblocker.data.model.SponsorBlockCategory
import com.madblocker.data.model.ThemeMode
import com.madblocker.utils.PreferencesManager
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val prefs: PreferencesManager) {
    val themeMode: Flow<ThemeMode> = prefs.themeMode
    val language: Flow<LanguageMode> = prefs.language
    val autoReconnect: Flow<Boolean> = prefs.autoReconnect
    val wasProtected: Flow<Boolean> = prefs.wasProtected
    val upstreamDns: Flow<String> = prefs.upstreamDns
    val enabledSponsorCategories: Flow<Set<SponsorBlockCategory>> = prefs.enabledSponsorCategories

    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setLanguage(language: LanguageMode) = prefs.setLanguage(language)
    suspend fun setAutoReconnect(enabled: Boolean) = prefs.setAutoReconnect(enabled)
    suspend fun setWasProtected(active: Boolean) = prefs.setWasProtected(active)
    suspend fun setSponsorCategoryEnabled(category: SponsorBlockCategory, enabled: Boolean) =
        prefs.setSponsorCategoryEnabled(category, enabled)

    suspend fun restoreDefaults() = prefs.restoreDefaults()
}
