package com.datasaverpro.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [LogEntryEntity::class, AppUsageEntity::class, DailyUsageEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class DataSaverDatabase : RoomDatabase() {
    abstract fun logDao(): LogDao
    abstract fun appUsageDao(): AppUsageDao
    abstract fun dailyUsageDao(): DailyUsageDao

    companion object {
        const val NAME = "data_saver_pro.db"
    }
}
