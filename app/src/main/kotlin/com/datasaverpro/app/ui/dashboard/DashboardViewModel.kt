package com.datasaverpro.app.ui.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.data.model.AppRule
import com.datasaverpro.app.data.model.GlobalSettings
import com.datasaverpro.app.data.model.SelectionMode
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.AppSelectionRepository
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.repository.UsageHistoryRepository
import com.datasaverpro.app.rules.DeviceState
import com.datasaverpro.app.rules.DeviceStateMonitor
import com.datasaverpro.app.service.BatteryOptimizations
import com.datasaverpro.app.service.TunnelState
import com.datasaverpro.app.service.VpnController
import com.datasaverpro.app.service.VpnStatus
import com.datasaverpro.app.stats.DeviceTrafficStats
import com.datasaverpro.app.stats.StatsCollector
import com.datasaverpro.app.stats.StatsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ControlledAppRow(val packageName: String, val label: String, val rule: AppRule?)

data class TodayAppRow(
    val packageName: String,
    val label: String,
    val uploadBytes: Long,
    val downloadBytes: Long,
    val quotaBytes: Long?,
) {
    val usedBytes: Long get() = uploadBytes + downloadBytes
}

/** Device-wide mobile / Wi-Fi usage for today, read from NetworkStatsManager. */
data class DeviceTrafficUiState(
    val loaded: Boolean = false,
    val mobileBytes: Long? = null,
    val wifiBytes: Long? = null,
)

data class DashboardUiState(
    val status: VpnStatus = VpnStatus(),
    val stats: StatsSnapshot = StatsSnapshot(),
    val settings: GlobalSettings = GlobalSettings.Default,
    val selectedCount: Int = 0,
    val controlledApps: List<ControlledAppRow> = emptyList(),
    val activeRuleCount: Int = 0,
    val device: DeviceState = DeviceState(),
    val ignoringBatteryOptimizations: Boolean = true,
    val todayTotalBytes: Long = 0,
    val todayUploadBytes: Long = 0,
    val todayDownloadBytes: Long = 0,
    val todayApps: List<TodayAppRow> = emptyList(),
    /** Sum of enabled per-app daily quotas; null when no valid quota is set. */
    val budgetTotalBytes: Long? = null,
    val budgetAppCount: Int = 0,
    val deviceTraffic: DeviceTrafficUiState = DeviceTrafficUiState(),
) {
    val running: Boolean get() = status.isActive

    val quotaAlerts: Int get() = todayApps.count { row ->
        val limit = row.quotaBytes ?: return@count false
        limit > 0 && row.usedBytes >= limit
    }
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val controller: VpnController,
    private val settingsRepository: SettingsRepository,
    private val selectionRepository: AppSelectionRepository,
    private val statsCollector: StatsCollector,
    private val usageHistory: UsageHistoryRepository,
    private val appInfo: AppInfoLookup,
    deviceStateMonitor: DeviceStateMonitor,
) : ViewModel() {

    private val deviceTraffic = MutableStateFlow(DeviceTrafficUiState())

    private val core = combine(
        controller.status,
        statsCollector.snapshot,
        selectionRepository.selectedPackages,
        settingsRepository.settings,
        deviceStateMonitor.state,
    ) { status, stats, selected, settings, device ->
        Core(status, stats, selected, settings, device)
    }

    private val withRules = combine(core, settingsRepository.rules) { c, rules ->
        val budgetRules = rules.values.filter { it.enabled && it.dailyQuota?.isValid == true }
        val budgetTotal = if (budgetRules.isEmpty()) {
            null
        } else {
            budgetRules.sumOf { it.dailyQuota?.limitBytes ?: 0L }
        }
        DashboardUiState(
            status = c.status,
            stats = c.stats,
            settings = c.settings,
            selectedCount = c.selected.size,
            controlledApps = c.selected.sorted().map { pkg ->
                ControlledAppRow(pkg, appInfo.labelForPackage(pkg), rules[pkg])
            },
            activeRuleCount = rules.values.count { it.isActive },
            device = c.device,
            ignoringBatteryOptimizations = BatteryOptimizations.isIgnoringBatteryOptimizations(context),
            budgetTotalBytes = budgetTotal,
            budgetAppCount = budgetRules.size,
        )
    }

    val uiState: StateFlow<DashboardUiState> =
        combine(
            withRules,
            usageHistory.observeDay(),
            settingsRepository.rules,
            deviceTraffic,
        ) { state, rows, rules, traffic ->
            val sorted = rows.sortedByDescending { it.totalBytes }
            val todayApps = sorted.map { row ->
                val quota = rules[row.packageName]?.takeIf { it.enabled }?.dailyQuota
                TodayAppRow(
                    packageName = row.packageName,
                    label = appInfo.labelForPackage(row.packageName),
                    uploadBytes = row.uploadBytes,
                    downloadBytes = row.downloadBytes,
                    quotaBytes = quota?.takeIf { it.isValid }?.limitBytes,
                )
            }
            state.copy(
                todayTotalBytes = rows.sumOf { it.totalBytes },
                todayUploadBytes = rows.sumOf { it.uploadBytes },
                todayDownloadBytes = rows.sumOf { it.downloadBytes },
                todayApps = todayApps,
                deviceTraffic = traffic,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    /** Re-read device-wide mobile / Wi-Fi usage for today (requires Usage Access). */
    fun refreshDeviceTraffic() {
        viewModelScope.launch {
            val today = withContext(Dispatchers.IO) { DeviceTrafficStats.queryToday(context) }
            deviceTraffic.value = DeviceTrafficUiState(
                loaded = true,
                mobileBytes = today.mobileBytes,
                wifiBytes = today.wifiBytes,
            )
        }
    }

    fun pauseResume() {
        if (uiState.value.status.state == TunnelState.PAUSED) controller.resume() else controller.pause()
    }

    fun setDataSaver(value: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(dataSaverEnabled = value) }
        }
    }

    fun setSelectionMode(mode: SelectionMode) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(selectionMode = mode) }
        }
    }

    private data class Core(
        val status: VpnStatus,
        val stats: StatsSnapshot,
        val selected: Set<String>,
        val settings: GlobalSettings,
        val device: DeviceState,
    )
}
