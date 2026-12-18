package com.datasaverpro.app.stats

import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.AppUsageRecord
import com.datasaverpro.app.repository.StatsRepository
import com.datasaverpro.app.repository.UsageHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe, low-overhead traffic accounting. The packet path calls the
 * `record*`/`on*` methods (all lock-free atomics); the service samples once per
 * second — but only while the UI is visible or the tunnel is up — to compute
 * live/avg/peak throughput and publish a [StatsSnapshot].
 *
 * Cumulative per-app byte totals are checkpointed to [StatsRepository] so they
 * survive process death; on start the persisted totals are loaded as a baseline.
 */
class StatsCollector(
    private val statsRepository: StatsRepository,
    private val usageHistory: UsageHistoryRepository,
    private val appInfo: AppInfoLookup,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    private class Counters {
        val up = AtomicLong(0)
        val down = AtomicLong(0)
        @Volatile var lastActiveMillis = 0L
        val upMeter = ThroughputMeter()
        val downMeter = ThroughputMeter()
        @Volatile var liveUp = 0L
        @Volatile var liveDown = 0L
    }

    private val perUid = ConcurrentHashMap<Int, Counters>()
    private val totalUp = AtomicLong(0)
    private val totalDown = AtomicLong(0)

    private val activeConnections = AtomicInteger(0)
    private val throttledConnections = AtomicLong(0)
    private val blockedConnections = AtomicLong(0)
    private val dnsQueries = AtomicLong(0)
    private val connectLatencySum = AtomicLong(0)
    private val connectLatencyCount = AtomicLong(0)

    @Volatile private var sessionStart = 0L
    @Volatile private var lastReset = clock()

    /**
     * Per-uid cumulative counters at the last daily-history checkpoint. Deltas
     * between checkpoints are added to the current local day, so the history is
     * independent of the monotonic session counters.
     */
    private val lastHistoryTotals = ConcurrentHashMap<Int, LongArray>()
    private val historyLock = Any()

    private val globalUpMeter = ThroughputMeter()
    private val globalDownMeter = ThroughputMeter()

    private val _snapshot = MutableStateFlow(StatsSnapshot())
    val snapshot: StateFlow<StatsSnapshot> = _snapshot.asStateFlow()

    // ---- lifecycle ----------------------------------------------------------

    /** Load persisted per-app baselines and mark the session start. */
    suspend fun startSession() {
        sessionStart = clock()
        var upSum = 0L
        var downSum = 0L
        statsRepository.current().forEach { rec ->
            val c = perUid.getOrPut(rec.uid) { Counters() }
            c.up.set(rec.totalUpload)
            c.down.set(rec.totalDownload)
            c.lastActiveMillis = rec.lastActiveMillis
            upSum += rec.totalUpload
            downSum += rec.totalDownload
        }
        // Replace (not accumulate) totals: a restart in the same process must
        // not double-count the persisted baseline.
        totalUp.set(upSum)
        totalDown.set(downSum)
        // Everything already persisted belongs to previous checkpoints (possibly
        // earlier days); only bytes from now on count toward today's history.
        synchronized(historyLock) {
            lastHistoryTotals.clear()
            perUid.forEach { (uid, c) ->
                lastHistoryTotals[uid] = longArrayOf(c.up.get(), c.down.get())
            }
        }
    }

    // ---- hot path (lock-free) ----------------------------------------------

    fun recordUpload(uid: Int, bytes: Long) {
        if (bytes <= 0) return
        counters(uid).let { it.up.addAndGet(bytes); it.lastActiveMillis = clock() }
        totalUp.addAndGet(bytes)
    }

    fun recordDownload(uid: Int, bytes: Long) {
        if (bytes <= 0) return
        counters(uid).let { it.down.addAndGet(bytes); it.lastActiveMillis = clock() }
        totalDown.addAndGet(bytes)
    }

    fun onFlowOpened(uid: Int, throttled: Boolean, blocked: Boolean) {
        if (blocked) { blockedConnections.incrementAndGet(); return }
        activeConnections.incrementAndGet()
        if (throttled) throttledConnections.incrementAndGet()
    }

    fun onFlowClosed(uid: Int) {
        activeConnections.updateAndGet { if (it > 0) it - 1 else 0 }
    }

    fun onDnsQuery() { dnsQueries.incrementAndGet() }

    fun recordConnectLatency(millis: Long) {
        if (millis < 0) return
        connectLatencySum.addAndGet(millis)
        connectLatencyCount.incrementAndGet()
    }

    private fun counters(uid: Int) = perUid.getOrPut(uid) { Counters() }

    // ---- sampling (called ~1 Hz) -------------------------------------------

    fun sample(): StatsSnapshot {
        val tUp = totalUp.get()
        val tDown = totalDown.get()
        val liveUp = globalUpMeter.sample(tUp)
        val liveDown = globalDownMeter.sample(tDown)
        val now = clock()

        val apps = perUid.entries.map { (uid, c) ->
            val up = c.up.get(); val down = c.down.get()
            c.liveUp = c.upMeter.sample(up)
            c.liveDown = c.downMeter.sample(down)
            AppStat(
                uid = uid,
                packageName = appInfo.packagesForUid(uid).firstOrNull(),
                uploadBytes = up,
                downloadBytes = down,
                liveUploadBps = c.liveUp,
                liveDownloadBps = c.liveDown,
                active = now - c.lastActiveMillis < ACTIVE_WINDOW_MILLIS,
            )
        }.sortedByDescending { it.uploadBytes + it.downloadBytes }

        val latencyCount = connectLatencyCount.get()
        val snap = StatsSnapshot(
            totalUpload = tUp,
            totalDownload = tDown,
            liveUploadBps = liveUp,
            liveDownloadBps = liveDown,
            avgUploadBps = globalUpMeter.average(tUp),
            avgDownloadBps = globalDownMeter.average(tDown),
            peakUploadBps = globalUpMeter.peakBps,
            peakDownloadBps = globalDownMeter.peakBps,
            activeConnections = activeConnections.get(),
            throttledConnections = throttledConnections.get(),
            blockedConnections = blockedConnections.get(),
            dnsQueries = dnsQueries.get(),
            avgConnectLatencyMillis = if (latencyCount > 0) connectLatencySum.get() / latencyCount else 0,
            sessionStartMillis = sessionStart,
            lastResetMillis = lastReset,
            perApp = apps,
        )
        _snapshot.value = snap
        return snap
    }

    /** Snapshot the cumulative per-app totals for durable persistence. */
    fun checkpoint(): List<AppUsageRecord> = perUid.entries.map { (uid, c) ->
        AppUsageRecord(
            uid = uid,
            packageName = appInfo.packagesForUid(uid).firstOrNull().orEmpty(),
            totalUpload = c.up.get(),
            totalDownload = c.down.get(),
            lastActiveMillis = c.lastActiveMillis,
        )
    }

    /**
     * Persist cumulative totals AND fold the bytes since the previous checkpoint
     * into today's daily history. Called every 15 s by the engine and once on
     * stop, so a quota is enforced against usage that survives process death.
     */
    suspend fun checkpointPersisted() {
        val now = clock()
        val day = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate().toEpochDay()
        val records = checkpoint()
        statsRepository.upsert(records)

        val deltas = ArrayList<Delta>(records.size)
        synchronized(historyLock) {
            for (rec in records) {
                val prev = lastHistoryTotals[rec.uid]
                val up = rec.totalUpload
                val down = rec.totalDownload
                lastHistoryTotals[rec.uid] = longArrayOf(up, down)
                // A missing baseline means the counter started at zero during
                // this session (or after a stats reset), so count all of it.
                val prevUp = prev?.get(0) ?: 0L
                val prevDown = prev?.get(1) ?: 0L
                val dUp = up - prevUp
                val dDown = down - prevDown
                if (dUp > 0 || dDown > 0) {
                    deltas += Delta(rec.uid, rec.packageName, dUp.coerceAtLeast(0), dDown.coerceAtLeast(0))
                }
            }
        }
        for (d in deltas) {
            usageHistory.addDelta(day, d.uid, d.packageName, d.up, d.down, now)
        }
        usageHistory.trimOlderThan(day - HISTORY_RETENTION_DAYS)
    }

    private data class Delta(val uid: Int, val packageName: String, val up: Long, val down: Long)

    suspend fun reset() {
        perUid.clear()
        totalUp.set(0); totalDown.set(0)
        throttledConnections.set(0); blockedConnections.set(0); dnsQueries.set(0)
        connectLatencySum.set(0); connectLatencyCount.set(0)
        globalUpMeter.reset(); globalDownMeter.reset()
        synchronized(historyLock) { lastHistoryTotals.clear() }
        lastReset = clock()
        sessionStart = clock()
        statsRepository.reset()
        _snapshot.value = StatsSnapshot(sessionStartMillis = sessionStart, lastResetMillis = lastReset)
    }

    companion object {
        private const val ACTIVE_WINDOW_MILLIS = 5_000L
        // Keeps a full 30-day window available for the Monthly usage report
        // (the chart requests the last 30 days; one extra day absorbs timezone edges).
        private const val HISTORY_RETENTION_DAYS = 31L
    }
}
