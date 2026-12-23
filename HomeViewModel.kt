package com.madblocker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madblocker.data.model.VpnStats
import com.madblocker.repository.AppSelectionRepository
import com.madblocker.vpn.VpnStateHolder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    appSelectionRepository: AppSelectionRepository
) : ViewModel() {

    val stats: StateFlow<VpnStats> = combine(
        VpnStateHolder.state,
        VpnStateHolder.connectedSinceMs,
        VpnStateHolder.blockedCount,
        VpnStateHolder.allowedCount,
        appSelectionRepository.selectedCountFlow
    ) { state, since, blocked, allowed, selectedApps ->
        VpnStats(
            state = state,
            connectedSinceMs = since,
            blockedCount = blocked,
            allowedCount = allowed,
            selectedAppCount = selectedApps,
            errorMessage = VpnStateHolder.errorMessage.value
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VpnStats()
    )

    val errorMessage: StateFlow<String?> = VpnStateHolder.errorMessage

    fun clearError() {
        VpnStateHolder.clearError()
    }
}
