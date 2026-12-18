package com.datasaverpro.app.quota

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.datasaverpro.app.di.AppScope
import com.datasaverpro.app.log.LogCategory
import com.datasaverpro.app.log.Logger
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.repository.UsageHistoryRepository
import com.datasaverpro.app.service.NotificationHelper
import com.datasaverpro.app.stats.StatsCollector
import com.datasaverpro.app.utils.Format
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Periodically folds live counters into daily history, evaluates every app's
 * [com.datasaverpro.app.data.model.DataQuota], updates [QuotaGuard], and posts
 * at most one warning + one limit notification per app per day.
 *
 * Started/stopped with the tunnel session by
 * [com.datasaverpro.app.service.TrafficEngine]. Existing connections are not
 * torn down (documented limitation); new flows observe the verdict.
 */
@Singleton
class QuotaMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
    @AppScope private val scope: CoroutineScope,
    private val stats: StatsCollector,
    private val usageHistory: UsageHistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val appInfo: AppInfoLookup,
    private val quotaGuard: QuotaGuard,
    private val logger: Logger,
) {
    private var job: Job? = null
    private val notified = ConcurrentHashMap.newKeySet<String>()
    private var currentDay: Long = Long.MIN_VALUE
    private val clock: () -> Long = System::currentTimeMillis
    private val zoneId: ZoneId = ZoneId.systemDefault()

    fun start() {
        if (job?.isActive == true) return
        logger.i(LogCategory.SYSTEM, "Quota monitor started")
        job = scope.launch {
            // First check immediately, then every 20 s (cheap: one checkpoint +
            // in-memory rule evaluation).
            while (isActive) {
                runCatching { evaluate() }
                    .onFailure { logger.w(LogCategory.ERROR, "quota evaluation failed: ${it.message}") }
                delay(INTERVAL_MILLIS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        quotaGuard.clear()
    }

    /** Visible for tests / manual refresh. */
    suspend fun evaluate() {
        // Persist counters first so "today" includes the freshest usage.
        stats.checkpointPersisted()

        val now = clock()
        val day = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate().toEpochDay()
        if (day != currentDay) {
            currentDay = day
            notified.clear()
        }

        val rules = settingsRepository.currentRules()
        val alertsEnabled = settingsRepository.current().quotaAlertsEnabled
        val totals = usageHistory.totalsForDay(day)
        val states = HashMap<Int, QuotaState>()

        for ((pkg, rule) in rules) {
            val quota = rule.dailyQuota?.takeIf { rule.enabled && it.isValid } ?: continue
            val uid = appInfo.uidForPackage(pkg) ?: continue
            val used = totals[uid] ?: 0L

            QuotaPolicy.stateFor(used, quota)?.let { state ->
                states[uid] = state
                if (alertsEnabled) {
                    notifyOnce(
                        key = "limit:$pkg:$day",
                        title = context.getString(com.datasaverpro.app.R.string.quota_notification_title),
                        text = "${appInfo.labelForPackage(pkg)} used ${Format.bytes(used)} " +
                            "of ${Format.bytes(quota.limitBytes)} today. " +
                            if (state.blocked) "New connections are blocked." else "New connections are throttled.",
                        pkg = pkg,
                    )
                }
            }
            if (alertsEnabled && quota.isWarning(used)) {
                notifyOnce(
                    key = "warn:$pkg:$day",
                    title = context.getString(com.datasaverpro.app.R.string.quota_warning_title),
                    text = "${appInfo.labelForPackage(pkg)} used ${Format.bytes(used)} " +
                        "of ${Format.bytes(quota.limitBytes)} today (${quota.alertPercent}% alert).",
                    pkg = pkg,
                )
            }
        }
        quotaGuard.set(states)
    }

    @SuppressLint("MissingPermission")
    private fun notifyOnce(key: String, title: String, text: String, pkg: String) {
        if (!notified.add(key)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            NotificationHelper.ensureQuotaChannel(context)
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            nm.notify(
                NotificationHelper.quotaNotificationId(pkg),
                NotificationHelper.buildQuotaAlert(context, title, text),
            )
        }
    }

    companion object {
        private const val INTERVAL_MILLIS = 20_000L
    }
}
