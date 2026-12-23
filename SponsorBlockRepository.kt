package com.madblocker.sponsorblock

import com.madblocker.data.model.SponsorBlockCategory
import com.madblocker.data.model.SponsorBlockSegment
import com.madblocker.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SponsorBlockRepository(
    private val api: SponsorBlockApi,
    private val settingsRepository: SettingsRepository
) {
    val enabledCategories: Flow<Set<SponsorBlockCategory>> = settingsRepository.enabledSponsorCategories

    suspend fun toggleCategory(category: SponsorBlockCategory, enabled: Boolean) {
        settingsRepository.setSponsorCategoryEnabled(category, enabled)
    }

    suspend fun lookupSegments(
        videoId: String,
        categories: Set<SponsorBlockCategory>
    ): Result<List<SponsorBlockSegment>> {
        return api.fetchSkipSegments(videoId, categories)
    }
}
