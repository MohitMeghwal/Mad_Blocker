package com.madblocker.vpn

import com.madblocker.data.model.ProtectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object VpnStateHolder {
    private val _state = MutableStateFlow(ProtectionState.DISCONNECTED)
    val state: StateFlow<ProtectionState> = _state.asStateFlow()

    private val _connectedSinceMs = MutableStateFlow<Long?>(null)
    val connectedSinceMs: StateFlow<Long?> = _connectedSinceMs.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _blockedCount = MutableStateFlow(0L)
    val blockedCount: StateFlow<Long> = _blockedCount.asStateFlow()

    private val _allowedCount = MutableStateFlow(0L)
    val allowedCount: StateFlow<Long> = _allowedCount.asStateFlow()

    fun setConnecting() {
        _errorMessage.value = null
        _state.value = ProtectionState.CONNECTING
    }

    fun setProtected() {
        _errorMessage.value = null
        _connectedSinceMs.value = System.currentTimeMillis()
        _state.value = ProtectionState.PROTECTED
    }

    fun setDisconnected() {
        _connectedSinceMs.value = null
        _state.value = ProtectionState.DISCONNECTED
    }

    fun setError(message: String) {
        _connectedSinceMs.value = null
        _errorMessage.value = message
        _state.value = ProtectionState.ERROR
    }

    fun clearError() {
        _errorMessage.value = null
        if (_state.value == ProtectionState.ERROR) {
            _state.value = ProtectionState.DISCONNECTED
        }
    }

    fun seedCounters(blocked: Long, allowed: Long) {
        _blockedCount.value = blocked
        _allowedCount.value = allowed
    }

    fun incrementBlocked() {
        _blockedCount.value = _blockedCount.value + 1L
    }

    fun incrementAllowed() {
        _allowedCount.value = _allowedCount.value + 1L
    }

    fun resetCounters() {
        _blockedCount.value = 0L
        _allowedCount.value = 0L
    }
}
