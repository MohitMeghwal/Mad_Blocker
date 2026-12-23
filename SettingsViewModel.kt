package com.madblocker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madblocker.data.model.LanguageMode
import com.madblocker.data.model.ThemeMode
import com.madblocker.repository.BlocklistRepository
import com.madblocker.repository.SettingsRepository
import com.madblocker.vpn.VpnStateHolder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val blocklistRepository: BlocklistRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.DARK)

    val language: StateFlow<LanguageMode> = settingsRepository.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LanguageMode.ENGLISH)

    val autoReconnect: StateFlow<Boolean> = settingsRepository.autoReconnect
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setLanguage(mode: LanguageMode) {
        viewModelScope.launch { settingsRepository.setLanguage(mode) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoReconnect(enabled) }
    }

    fun clearHistory(onDone: () -> Unit) {
        viewModelScope.launch {
            blocklistRepository.clearActivityHistory()
            VpnStateHolder.resetCounters()
            onDone()
        }
    }

    fun restoreDefaults(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.restoreDefaults()
            blocklistRepository.restoreDefaults()
            onDone()
        }
    }
}
