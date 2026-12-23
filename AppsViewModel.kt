package com.madblocker.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madblocker.data.model.AppInfo
import com.madblocker.repository.AppSelectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppsViewModel(
    private val repository: AppSelectionRepository
) : ViewModel() {

    private val allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    val filteredApps: StateFlow<List<AppInfo>> = combine(allApps, _searchQuery) { apps, query ->
        if (query.isBlank()) apps
        else apps.filter {
            it.appName.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedCount: StateFlow<Int> = combine(allApps, _searchQuery) { apps, _ ->
        apps.count { it.isSelected }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _isLoading.value = true
            allApps.value = repository.loadInstalledApps()
            _isLoading.value = false
        }
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun toggleApp(packageName: String) {
        allApps.value = allApps.value.map {
            if (it.packageName == packageName) it.copy(isSelected = !it.isSelected) else it
        }
    }

    fun selectAll() {
        allApps.value = allApps.value.map { it.copy(isSelected = true) }
    }

    fun deselectAll() {
        allApps.value = allApps.value.map { it.copy(isSelected = false) }
    }

    fun saveSelection(onSaved: (Int) -> Unit) {
        viewModelScope.launch {
            val current = allApps.value
            repository.saveSelection(current)
            onSaved(current.count { it.isSelected })
        }
    }
}
