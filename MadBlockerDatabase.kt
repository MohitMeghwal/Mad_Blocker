package com.madblocker.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.madblocker.data.model.RuleType

class RuleTypeConverter {
    @TypeConverter
    fun fromRuleType(type: RuleType): String = type.name

    @TypeConverter
    fun toRuleType(value: String): RuleType =
        runCatching { RuleType.valueOf(value) }.getOrDefault(RuleType.BLOCK)
}

@Database(
    entities = [
        BlockRuleEntity::class,
        SelectedAppEntity::class,
        ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RuleTypeConverter::class)
abstract class MadBlockerDatabase : RoomDatabase() {
    abstract fun blockRuleDao(): BlockRuleDao
    abstract fun selectedAppDao(): SelectedAppDao
    abstract fun activityLogDao(): ActivityLogDao

    companion object {
        @Volatile
        private var instance: MadBlockerDatabase? = null

        fun getInstance(context: Context): MadBlockerDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MadBlockerDatabase::class.java,
                    "madblocker.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
