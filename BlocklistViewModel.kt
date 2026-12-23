package com.madblocker.ui.blocklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madblocker.data.model.BlocklistFilter
import com.madblocker.data.model.RuleType
import com.madblocker.data.model.SponsorBlockCategory
import com.madblocker.data.model.SponsorBlockSegment
import com.madblocker.database.BlockRuleEntity
import com.madblocker.repository.BlocklistRepository
import com.madblocker.sponsorblock.SponsorBlockRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BlocklistViewModel(
    private val blocklistRepository: BlocklistRepository,
    private val sponsorBlockRepository: SponsorBlockRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _filter = MutableStateFlow(BlocklistFilter.ALL)
    val filter: StateFlow<BlocklistFilter> = _filter

    private val _sponsorSegments = MutableStateFlow<List<SponsorBlockSegment>>(emptyList())
    val sponsorSegments: StateFlow<List<SponsorBlockSegment>> = _sponsorSegments

    private val _sponsorStatus = MutableStateFlow<String?>(null)
    val sponsorStatus: StateFlow<String?> = _sponsorStatus

    val enabledSponsorCategories: StateFlow<Set<SponsorBlockCategory>> =
        sponsorBlockRepository.enabledCategories.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            setOf(SponsorBlockCategory.SPONSOR, SponsorBlockCategory.SELF_PROMO)
        )

    val rules: StateFlow<List<BlockRuleEntity>> = combine(
        blocklistRepository.rulesFlow,
        _searchQuery,
        _filter
    ) { list, query, activeFilter ->
        list.filter { rule ->
            val matchesFilter = when (activeFilter) {
                BlocklistFilter.ALL -> true
                BlocklistFilter.BLOCKED -> rule.type == RuleType.BLOCK
                BlocklistFilter.ALLOWED -> rule.type == RuleType.ALLOW
            }
            val matchesQuery = query.isBlank() || rule.domain.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateSearch(q: String) {
        _searchQuery.value = q
    }

    fun updateFilter(filter: BlocklistFilter) {
        _filter.value = filter
    }

    fun addRule(domain: String, type: RuleType, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = blocklistRepository.addRule(domain, type)
            onResult(ok)
        }
    }

    fun toggleRule(rule: BlockRuleEntity) {
        viewModelScope.launch {
            blocklistRepository.toggleRule(rule)
        }
    }

    fun removeRule(domain: String, onDone: () -> Unit) {
        viewModelScope.launch {
            blocklistRepository.removeRule(domain)
            onDone()
        }
    }

    fun restoreDefaults(onDone: () -> Unit) {
        viewModelScope.launch {
            blocklistRepository.restoreDefaults()
            onDone()
        }
    }

    fun toggleSponsorCategory(category: SponsorBlockCategory, enabled: Boolean) {
        viewModelScope.launch {
            sponsorBlockRepository.toggleCategory(category, enabled)
        }
    }

    fun lookupSponsorSegments(videoId: String) {
        val cats = enabledSponsorCategories.value
        if (videoId.isBlank()) {
            _sponsorStatus.value = "Enter a YouTube video ID (e.g. dQw4w9WgXcQ)."
            return
        }
        viewModelScope.launch {
            _sponsorStatus.value = "Checking SponsorBlock API…"
            val res = sponsorBlockRepository.lookupSegments(videoId, cats)
            res.onSuccess { list ->
                _sponsorSegments.value = list
                _sponsorStatus.value = if (list.isEmpty()) {
                    "No community skip segments found for this video ID."
                } else {
                    "Found ${list.size} segment(s) from SponsorBlock."
                }
            }.onFailure { err ->
                _sponsorSegments.value = emptyList()
                _sponsorStatus.value = "Lookup failed: ${err.localizedMessage ?: "Network error"}"
            }
        }
    }
}
