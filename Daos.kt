package com.madblocker.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockRuleDao {
    @Query("SELECT * FROM block_rules ORDER BY domain ASC")
    fun observeAll(): Flow<List<BlockRuleEntity>>

    @Query("SELECT * FROM block_rules")
    suspend fun getAll(): List<BlockRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: BlockRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<BlockRuleEntity>)

    @Update
    suspend fun update(rule: BlockRuleEntity)

    @Query("DELETE FROM block_rules WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM block_rules")
    suspend fun deleteAll()
}

@Dao
interface SelectedAppDao {
    @Query("SELECT * FROM selected_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<SelectedAppEntity>>

    @Query("SELECT packageName FROM selected_apps")
    suspend fun getAllPackageNames(): List<String>

    @Query("SELECT COUNT(*) FROM selected_apps")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(apps: List<SelectedAppEntity>)

    @Query("DELETE FROM selected_apps")
    suspend fun deleteAll()
}

@Dao
interface ActivityLogDao {
    @Query("SELECT COUNT(*) FROM activity_logs WHERE blocked = 1")
    fun observeBlockedCount(): Flow<Long>

    @Query("SELECT COUNT(*) FROM activity_logs WHERE blocked = 0")
    fun observeAllowedCount(): Flow<Long>

    @Insert
    suspend fun insert(log: ActivityLogEntity)

    @Query("DELETE FROM activity_logs WHERE id NOT IN (SELECT id FROM activity_logs ORDER BY id DESC LIMIT :maxRows)")
    suspend fun trimTo(maxRows: Int)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAll()
}
