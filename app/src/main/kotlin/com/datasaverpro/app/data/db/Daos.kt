package com.datasaverpro.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LogDao {
    @Insert
    suspend fun insertAll(entries: List<LogEntryEntity>)

    @Query("SELECT * FROM logs ORDER BY id DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<LogEntryEntity>>

    @Query("SELECT * FROM logs ORDER BY id ASC")
    suspend fun all(): List<LogEntryEntity>

    @Query("SELECT COUNT(*) FROM logs")
    suspend fun count(): Int

    /** Delete everything but the newest [keep] rows (ring-buffer trim). */
    @Query("DELETE FROM logs WHERE id NOT IN (SELECT id FROM logs ORDER BY id DESC LIMIT :keep)")
    suspend fun trimTo(keep: Int)

    @Query("DELETE FROM logs")
    suspend fun clear()
}

@Dao
interface AppUsageDao {
    @Upsert
    suspend fun upsertAll(rows: List<AppUsageEntity>)

    @Query("SELECT * FROM app_usage")
    fun observeAll(): Flow<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage")
    suspend fun getAll(): List<AppUsageEntity>

    @Query("DELETE FROM app_usage")
    suspend fun clear()
}

@Dao
interface DailyUsageDao {
    /** Atomically add a checkpoint delta to (day, uid), creating the row if needed. */
    @Query(
        """
        INSERT INTO daily_usage(epochDay, uid, packageName, uploadBytes, downloadBytes, updatedAtMillis)
        VALUES (:epochDay, :uid, :packageName, :upload, :download, :updatedAt)
        ON CONFLICT(epochDay, uid) DO UPDATE SET
            uploadBytes = uploadBytes + excluded.uploadBytes,
            downloadBytes = downloadBytes + excluded.downloadBytes,
            packageName = excluded.packageName,
            updatedAtMillis = excluded.updatedAtMillis
        """,
    )
    suspend fun addDelta(
        epochDay: Long,
        uid: Int,
        packageName: String,
        upload: Long,
        download: Long,
        updatedAt: Long,
    )

    @Query("SELECT * FROM daily_usage WHERE epochDay >= :fromEpochDay ORDER BY epochDay ASC")
    fun observeFrom(fromEpochDay: Long): Flow<List<DailyUsageEntity>>

    @Query("SELECT * FROM daily_usage WHERE epochDay = :epochDay")
    fun observeDay(epochDay: Long): Flow<List<DailyUsageEntity>>

    @Query("SELECT * FROM daily_usage WHERE epochDay = :epochDay")
    suspend fun forDay(epochDay: Long): List<DailyUsageEntity>

    @Query("SELECT * FROM daily_usage WHERE epochDay >= :fromEpochDay")
    suspend fun forRange(fromEpochDay: Long): List<DailyUsageEntity>

    @Query("DELETE FROM daily_usage WHERE epochDay < :olderThan")
    suspend fun trimOlderThan(olderThan: Long)

    @Query("DELETE FROM daily_usage")
    suspend fun clear()
}
