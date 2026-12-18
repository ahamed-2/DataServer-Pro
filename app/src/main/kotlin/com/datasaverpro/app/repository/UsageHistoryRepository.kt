package com.datasaverpro.app.repository

import com.datasaverpro.app.data.db.DailyUsageDao
import com.datasaverpro.app.data.db.DailyUsageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** One app's usage on one local-calendar day. */
data class DailyUsageRecord(
    val epochDay: Long,
    val uid: Int,
    val packageName: String,
    val uploadBytes: Long,
    val downloadBytes: Long,
) {
    val totalBytes: Long get() = uploadBytes + downloadBytes
}

/**
 * Long-term (31-day) per-app usage history, checkpointed from [com.datasaverpro.app.stats.StatsCollector].
 * This is the source of truth for daily quotas and the usage chart; it survives
 * process death and tunnel restarts.
 */
interface UsageHistoryRepository {
    /** All rows from [fromEpochDay] (inclusive) onward, ordered by day. */
    fun observeFrom(fromEpochDay: Long): Flow<List<DailyUsageRecord>>
    fun observeDay(epochDay: Long = LocalDate.now().toEpochDay()): Flow<List<DailyUsageRecord>>
    suspend fun totalsForDay(epochDay: Long = LocalDate.now().toEpochDay()): Map<Int, Long>
    suspend fun addDelta(
        epochDay: Long,
        uid: Int,
        packageName: String,
        uploadBytes: Long,
        downloadBytes: Long,
        nowMillis: Long,
    )
    fun observeRecent(days: Int = 7): Flow<List<DailyUsageRecord>>
    suspend fun trimOlderThan(epochDay: Long)
    suspend fun clear()
}

/** Room-backed [UsageHistoryRepository]. */
class RoomUsageHistoryRepository(private val dao: DailyUsageDao) : UsageHistoryRepository {

    override fun observeFrom(fromEpochDay: Long): Flow<List<DailyUsageRecord>> =
        dao.observeFrom(fromEpochDay).map { rows -> rows.map { it.toRecord() } }

    override fun observeDay(epochDay: Long): Flow<List<DailyUsageRecord>> =
        dao.observeDay(epochDay).map { rows -> rows.map { it.toRecord() } }

    override suspend fun totalsForDay(epochDay: Long): Map<Int, Long> =
        dao.forDay(epochDay).associate { it.uid to (it.uploadBytes + it.downloadBytes) }

    override suspend fun addDelta(
        epochDay: Long,
        uid: Int,
        packageName: String,
        uploadBytes: Long,
        downloadBytes: Long,
        nowMillis: Long,
    ) {
        if (uploadBytes <= 0 && downloadBytes <= 0) return
        dao.addDelta(epochDay, uid, packageName, uploadBytes, downloadBytes, nowMillis)
    }

    override fun observeRecent(days: Int): Flow<List<DailyUsageRecord>> {
        val from = LocalDate.now().minusDays((days - 1).coerceAtLeast(0).toLong()).toEpochDay()
        return observeFrom(from)
    }

    override suspend fun trimOlderThan(epochDay: Long) = dao.trimOlderThan(epochDay)

    override suspend fun clear() = dao.clear()

    private fun DailyUsageEntity.toRecord() =
        DailyUsageRecord(epochDay, uid, packageName, uploadBytes, downloadBytes)
}
