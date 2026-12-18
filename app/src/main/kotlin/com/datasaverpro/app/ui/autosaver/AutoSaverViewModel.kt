package com.datasaverpro.app.ui.autosaver

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.data.model.AppRule
import com.datasaverpro.app.data.model.GlobalSettings
import com.datasaverpro.app.data.model.Schedule
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.rules.DeviceState
import com.datasaverpro.app.rules.DeviceStateMonitor
import com.datasaverpro.app.service.VpnController
import com.datasaverpro.app.service.VpnStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class ScheduleRow(
    val packageName: String,
    val label: String,
    val hours: String,
    val days: String,
)

data class AutoSaverUiState(
    val settings: GlobalSettings = GlobalSettings.Default,
    val device: DeviceState = DeviceState(),
    val status: VpnStatus = VpnStatus(),
    val notificationsAllowed: Boolean = true,
    val blockedCount: Int = 0,
    val cappedCount: Int = 0,
    val quotaLimitedCount: Int = 0,
    val quotaAppCount: Int = 0,
    val schedules: List<ScheduleRow> = emptyList(),
) {
    val tunnelActive: Boolean get() = status.isActive

    /**
     * Automations that are actually effective right now, out of four:
     * background data blocking, low data mode, quota alerts, scheduling.
     */
    val automationsActive: Int
        get() = listOf(
            settings.dataSaverEnabled && device.usageAccessGranted,
            settings.lowDataModeEnabled,
            settings.quotaAlertsEnabled && notificationsAllowed && quotaAppCount > 0,
            schedules.isNotEmpty(),
        ).count { it }
}

@HiltViewModel
class AutoSaverViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val appInfo: AppInfoLookup,
    private val controller: VpnController,
    deviceStateMonitor: DeviceStateMonitor,
) : ViewModel() {

    private val permissionsTick = MutableStateFlow(0)

    val uiState: StateFlow<AutoSaverUiState> = combine(
        settingsRepository.settings,
        settingsRepository.rules,
        controller.status,
        deviceStateMonitor.state,
        permissionsTick,
    ) { settings, rules, status, device, _ ->
        val enabledRules = rules.values.filter { it.enabled }
        val quotaRules = enabledRules.filter { it.dailyQuota?.isValid == true }
        AutoSaverUiState(
            settings = settings,
            device = device,
            status = status,
            notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            blockedCount = enabledRules.count { it.blocked },
            cappedCount = enabledRules.count { !it.blocked && it.hasActiveCap },
            quotaLimitedCount = quotaRules.size,
            quotaAppCount = quotaRules.size,
            schedules = collectSchedules(rules),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AutoSaverUiState())

    fun setDataSaver(value: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(dataSaverEnabled = value) }
        }
    }

    fun setLowDataMode(value: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(lowDataModeEnabled = value) }
        }
    }

    fun setQuotaAlerts(value: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(quotaAlertsEnabled = value) }
        }
    }

    /** Re-evaluate system notification permission after returning from settings. */
    fun refreshPermissions() {
        permissionsTick.value += 1
    }

    private fun collectSchedules(rules: Map<String, AppRule>): List<ScheduleRow> =
        rules.values
            .filter { it.enabled }
            .mapNotNull { rule ->
                val schedule = rule.schedule?.takeIf { !it.isEffectivelyUnset } ?: return@mapNotNull null
                ScheduleRow(
                    packageName = rule.packageName,
                    label = appInfo.labelForPackage(rule.packageName),
                    hours = formatHours(schedule),
                    days = formatDays(schedule.days),
                )
            }
            .sortedBy { it.label.lowercase() }

    private fun formatHours(schedule: Schedule): String {
        val start = "%02d:%02d".format(Locale.US, schedule.startMinute / 60, schedule.startMinute % 60)
        val end = "%02d:%02d".format(Locale.US, schedule.endMinute / 60, schedule.endMinute % 60)
        return "$start–$end"
    }

    private fun formatDays(days: Set<Int>): String {
        if (days.isEmpty() || days == (1..7).toSet()) return "Every day"
        val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return days.sorted().mapNotNull { names.getOrNull(it - 1) }.joinToString(", ")
    }
}
