package com.madblocker.repository

import android.content.Context
import com.madblocker.R
import com.madblocker.data.model.RuleType
import com.madblocker.database.ActivityLogDao
import com.madblocker.database.ActivityLogEntity
import com.madblocker.database.BlockRuleDao
import com.madblocker.database.BlockRuleEntity
import com.madblocker.utils.DomainValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

class BlocklistRepository(
    private val context: Context,
    private val blockRuleDao: BlockRuleDao,
    private val activityLogDao: ActivityLogDao
) {
    private val loadMutex = Mutex()
    private val allowSet = ConcurrentHashMap.newKeySet<String>()
    private val blockSet = ConcurrentHashMap.newKeySet<String>()
    @Volatile
    private var loaded = false

    val rulesFlow: Flow<List<BlockRuleEntity>> = blockRuleDao.observeAll()
    val blockedCountFlow: Flow<Long> = activityLogDao.observeBlockedCount()
    val allowedCountFlow: Flow<Long> = activityLogDao.observeAllowedCount()

    suspend fun ensureLoaded() {
        if (loaded) return
        loadMutex.withLock {
            if (loaded) return
            val existing = blockRuleDao.getAll()
            if (existing.isEmpty()) {
                seedDefaultRules()
            } else {
                refreshInMemorySets(existing)
            }
            loaded = true
        }
    }

    suspend fun refreshFromDatabase() {
        refreshInMemorySets(blockRuleDao.getAll())
    }

    private fun refreshInMemorySets(rules: List<BlockRuleEntity>) {
        allowSet.clear()
        blockSet.clear()
        for (rule in rules) {
            if (!rule.isEnabled) continue
            val normalized = DomainValidator.normalize(rule.domain)
            if (rule.type == RuleType.ALLOW) {
                allowSet.add(normalized)
            } else {
                blockSet.add(normalized)
            }
        }
    }

    fun shouldBlockDomain(normalizedDomain: String): Boolean {
        // Allowlist always takes priority over blocklist entries
        if (matchesAny(normalizedDomain, allowSet)) return false
        return matchesAny(normalizedDomain, blockSet)
    }

    private fun matchesAny(domain: String, set: Set<String>): Boolean {
        if (domain in set) return true
        var idx = domain.indexOf('.')
        while (idx != -1 && idx + 1 < domain.length) {
            val parent = domain.substring(idx + 1)
            if (parent in set) return true
            idx = domain.indexOf('.', idx + 1)
        }
        return false
    }

    suspend fun addRule(rawDomain: String, type: RuleType): Boolean {
        val normalized = DomainValidator.normalize(rawDomain)
        if (!DomainValidator.isValid(normalized)) return false
        val entity = BlockRuleEntity(
            domain = normalized,
            type = type,
            isEnabled = true,
            isDefault = false
        )
        blockRuleDao.upsert(entity)
        refreshFromDatabase()
        return true
    }

    suspend fun toggleRule(rule: BlockRuleEntity) {
        blockRuleDao.update(rule.copy(isEnabled = !rule.isEnabled))
        refreshFromDatabase()
    }

    suspend fun removeRule(domain: String) {
        blockRuleDao.deleteByDomain(domain)
        refreshFromDatabase()
    }

    suspend fun restoreDefaults() {
        blockRuleDao.deleteAll()
        seedDefaultRules()
    }

    private suspend fun seedDefaultRules() {
        val defaultDomains = readBundledBlocklist()
        val entities = defaultDomains.map {
            BlockRuleEntity(
                domain = it,
                type = RuleType.BLOCK,
                isEnabled = true,
                isDefault = true
            )
        }
        blockRuleDao.upsertAll(entities)
        refreshInMemorySets(entities)
    }

    private fun readBundledBlocklist(): List<String> {
        val result = ArrayList<String>()
        context.resources.openRawResource(R.raw.default_blocklist).use { stream ->
            BufferedReader(InputStreamReader(stream)).forEachLine { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                    val normalized = DomainValidator.normalize(trimmed)
                    if (DomainValidator.isValid(normalized)) {
                        result.add(normalized)
                    }
                }
            }
        }
        return result.distinct()
    }

    suspend fun recordActivity(domain: String, blocked: Boolean) {
        activityLogDao.insert(ActivityLogEntity(domain = domain, blocked = blocked))
        // Keep database bounded for 4 GB RAM & limited storage efficiency
        activityLogDao.trimTo(MAX_LOG_ROWS)
    }

    suspend fun clearActivityHistory() {
        activityLogDao.clearAll()
    }

    companion object {
        private const val MAX_LOG_ROWS = 10_000
    }
}
