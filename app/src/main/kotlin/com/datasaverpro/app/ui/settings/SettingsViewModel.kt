package com.datasaverpro.app.ui.settings

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.BuildConfig
import com.datasaverpro.app.data.model.GlobalSettings
import com.datasaverpro.app.data.model.Ipv6Mode
import com.datasaverpro.app.data.model.SelectionMode
import com.datasaverpro.app.log.LogLevel
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.rules.DeviceState
import com.datasaverpro.app.rules.DeviceStateMonitor
import com.datasaverpro.app.service.BatteryOptimizations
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
import javax.inject.Inject

data class SettingsUiState(
    val settings: GlobalSettings = GlobalSettings.Default,
    val device: DeviceState = DeviceState(),
    val status: VpnStatus = VpnStatus(),
    val vpnConsentNeeded: Boolean = false,
    val notificationsAllowed: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = true,
    val tunnelRunning: Boolean = false,
    val versionName: String = BuildConfig.VERSION_NAME,
    val netstackEngine: Boolean = BuildConfig.USE_NETSTACK,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val controller: VpnController,
    deviceStateMonitor: DeviceStateMonitor,
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        deviceStateMonitor.state,
        controller.status,
        refreshTick,
    ) { settings, device, status, _ ->
        SettingsUiState(
            settings = settings,
            device = device,
            status = status,
            vpnConsentNeeded = runCatching { controller.requiresConsent() }.getOrDefault(false),
            notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            ignoringBatteryOptimizations = BatteryOptimizations.isIgnoringBatteryOptimizations(context),
            tunnelRunning = status.isActive,
            versionName = BuildConfig.VERSION_NAME,
            netstackEngine = BuildConfig.USE_NETSTACK,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /** Re-check consent, notification and battery-optimization status on resume. */
    fun refreshPermissions() {
        refreshTick.value += 1
    }

    fun setSelectionMode(mode: SelectionMode) {
        update { it.copy(selectionMode = mode) }
        restartIfRunning()
    }

    fun setIpv6Mode(mode: Ipv6Mode) {
        update { it.copy(ipv6Mode = mode) }
        restartIfRunning()
    }

    fun setExemptDns(value: Boolean) = update { it.copy(exemptDns = value) }

    fun setAutoStart(value: Boolean) = update { it.copy(autoStartOnBoot = value) }

    fun setDataSaver(value: Boolean) = update { it.copy(dataSaverEnabled = value) }

    fun setLowDataMode(value: Boolean) = update { it.copy(lowDataModeEnabled = value) }

    fun setLogLevel(level: LogLevel) = update { it.copy(logLevel = level.ordinal) }

    private fun restartIfRunning() {
        if (uiState.value.tunnelRunning) controller.restart()
    }

    private fun update(transform: (GlobalSettings) -> GlobalSettings) {
        viewModelScope.launch { settingsRepository.updateSettings(transform) }
    }
}
