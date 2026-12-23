package com.madblocker.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.madblocker.data.model.RuleType

@Entity(tableName = "block_rules")
data class BlockRuleEntity(
    @PrimaryKey
    val domain: String,
    val type: RuleType,
    val isEnabled: Boolean = true,
    val isDefault: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "selected_apps")
data class SelectedAppEntity(
    @PrimaryKey
    val packageName: String,
    val appName: String,
    val selectedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val domain: String,
    val blocked: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)
