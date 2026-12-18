package com.datasaverpro.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.data.model.AppRule
import com.datasaverpro.app.network.UidResolver
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.DailyUsageRecord
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.repository.UsageHistoryRepository
import com.datasaverpro.app.stats.StatsCollector
import com.datasaverpro.app.stats.StatsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class RangeFilter(val label: String, val days: Int) {
    DAILY("Daily", 1),
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30),
}

data class AppStatRow(
    val uid: Int,
    val label: String,
    val packageName: String?,
    val uploadBytes: Long,
    val downloadBytes: Long,
    val liveUploadBps: Long,
    val liveDownloadBps: Long,
    val active: Boolean,
)

/** One local-calendar day's totals in the selected range. */
data class DayUsageTotal(
    val epochDay: Long,
    val uploadBytes: Long,
    val downloadBytes: Long,
) {
    val totalBytes: Long get() = uploadBytes + downloadBytes
}

/** One app's aggregated usage in the selected range, with its optional daily quota. */
data class AppUsageRow(
    val packageName: String,
    val label: String,
    val uploadBytes: Long,
    val downloadBytes: Long,
    val quotaBytes: Long?,
) {
    val totalBytes: Long get() = uploadBytes + downloadBytes
}

data class StatsUiState(
    val range: RangeFilter = RangeFilter.WEEKLY,
    val snapshot: StatsSnapshot = StatsSnapshot(),
    val sessionApps: List<AppStatRow> = emptyList(),
    val rangeTotalBytes: Long = 0,
    val rangeUploadBytes: Long = 0,
    val rangeDownloadBytes: Long = 0,
    val rangeApps: List<AppUsageRow> = emptyList(),
    val topConsumers: List<AppUsageRow> = emptyList(),
    val chartDays: List<DayUsageTotal> = emptyList(),
    val historyDays: List<DayUsageTotal> = emptyList(),
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val statsCollector: StatsCollector,
    private val appInfo: AppInfoLookup,
    private val usageHistory: UsageHistoryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val range = MutableStateFlow(RangeFilter.WEEKLY)

    val uiState: StateFlow<StatsUiState> = combine(
        statsCollector.snapshot,
        usageHistory.observeRecent(30),
        settingsRepository.rules,
        range,
    ) { snapshot, rows, rules, selectedRange ->
        buildState(snapshot, rows, rules, selectedRange)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun setRange(filter: RangeFilter) {
        range.value = filter
    }

    /** Reset session counters only; the daily history remains for quotas. */
    fun reset() {
        viewModelScope.launch { statsCollector.reset() }
    }

    /** Permanently delete the persisted usage history. Quotas start from zero. */
    fun clearHistory() {
        viewModelScope.launch { usageHistory.clear() }
    }

    private fun buildState(
        snapshot: StatsSnapshot,
        rows: List<DailyUsageRecord>,
        rules: Map<String, AppRule>,
        selectedRange: RangeFilter,
    ): StatsUiState {
        val today = LocalDate.now().toEpochDay()
        val startDay = today - (selectedRange.days - 1).toLong()
        val inRange = rows.filter { it.epochDay in startDay..today }
        val byDay = rows.groupBy { it.epochDay }

        fun dayTotal(day: Long): DayUsageTotal {
            val entries = byDay[day].orEmpty()
            return DayUsageTotal(
                epochDay = day,
                uploadBytes = entries.sumOf { it.uploadBytes },
                downloadBytes = entries.sumOf { it.downloadBytes },
            )
        }

        val chartStart = today - (if (selectedRange == RangeFilter.MONTHLY) 29L else 6L)
        val chartDays = (chartStart..today).map(::dayTotal)

        val historyDays = (startDay..today)
            .reversed()
            .map(::dayTotal)
            .filter { it.totalBytes > 0L }

        val rangeApps = inRange
            .groupBy { it.packageName }
            .map { (pkg, entries) ->
                val quota = rules[pkg]?.takeIf { it.enabled }?.dailyQuota?.takeIf { it.isValid }
                AppUsageRow(
                    packageName = pkg,
                    label = appInfo.labelForPackage(pkg),
                    uploadBytes = entries.sumOf { it.uploadBytes },
                    downloadBytes = entries.sumOf { it.downloadBytes },
                    quotaBytes = quota?.limitBytes,
                )
            }
            .sortedByDescending { it.totalBytes }

        val sessionApps = snapshot.perApp.map { s ->
            val label = when (s.uid) {
                UidResolver.UID_UNKNOWN -> "Unknown"
                else -> s.packageName?.let { appInfo.labelForPackage(it) } ?: "uid ${s.uid}"
            }
            AppStatRow(
                uid = s.uid,
                label = label,
                packageName = s.packageName,
                uploadBytes = s.uploadBytes,
                downloadBytes = s.downloadBytes,
                liveUploadBps = s.liveUploadBps,
                liveDownloadBps = s.liveDownloadBps,
                active = s.active,
            )
        }.sortedByDescending { it.downloadBytes + it.uploadBytes }

        return StatsUiState(
            range = selectedRange,
            snapshot = snapshot,
            sessionApps = sessionApps,
            rangeTotalBytes = inRange.sumOf { it.totalBytes },
            rangeUploadBytes = inRange.sumOf { it.uploadBytes },
            rangeDownloadBytes = inRange.sumOf { it.downloadBytes },
            rangeApps = rangeApps,
            topConsumers = rangeApps.filter { it.totalBytes > 0L }.take(5),
            chartDays = chartDays,
            historyDays = historyDays,
        )
    }
}
