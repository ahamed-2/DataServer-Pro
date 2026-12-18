package com.datasaverpro.app.ui.speed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.data.model.BandwidthLimit
import com.datasaverpro.app.data.model.GlobalSettings
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.service.VpnController
import com.datasaverpro.app.service.VpnStatus
import com.datasaverpro.app.stats.StatsCollector
import com.datasaverpro.app.stats.StatsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SpeedDirection(val label: String) {
    DOWNLOAD("Download"),
    UPLOAD("Upload"),
}

data class CappedAppRow(
    val packageName: String,
    val label: String,
    val download: BandwidthLimit,
    val upload: BandwidthLimit,
) {
    val hasDownload: Boolean get() = !download.isUnlimited
    val hasUpload: Boolean get() = !upload.isUnlimited
}

data class SpeedLimiterUiState(
    val settings: GlobalSettings = GlobalSettings.Default,
    val stats: StatsSnapshot = StatsSnapshot(),
    val status: VpnStatus = VpnStatus(),
    val direction: SpeedDirection = SpeedDirection.DOWNLOAD,
    val cappedApps: List<CappedAppRow> = emptyList(),
) {
    val tunnelActive: Boolean get() = status.isActive

    val currentLimit: BandwidthLimit
        get() = when (direction) {
            SpeedDirection.DOWNLOAD -> settings.defaultDownload
            SpeedDirection.UPLOAD -> settings.defaultUpload
        }
}

@HiltViewModel
class SpeedLimiterViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val statsCollector: StatsCollector,
    private val controller: VpnController,
    private val appInfo: AppInfoLookup,
) : ViewModel() {

    private val direction = MutableStateFlow(SpeedDirection.DOWNLOAD)

    val uiState: StateFlow<SpeedLimiterUiState> = combine(
        settingsRepository.settings,
        statsCollector.snapshot,
        controller.status,
        settingsRepository.rules,
        direction,
    ) { settings, stats, status, rules, dir ->
        SpeedLimiterUiState(
            settings = settings,
            stats = stats,
            status = status,
            direction = dir,
            cappedApps = rules.values
                .filter { it.enabled && !it.blocked && it.hasActiveCap }
                .map { rule ->
                    CappedAppRow(
                        packageName = rule.packageName,
                        label = appInfo.labelForPackage(rule.packageName),
                        download = rule.download,
                        upload = rule.upload,
                    )
                }
                .sortedBy { it.label.lowercase() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpeedLimiterUiState())

    fun setDirection(value: SpeedDirection) {
        direction.value = value
    }

    /** Persist the global fallback cap for [speedDirection]; takes effect live. */
    fun setLimit(speedDirection: SpeedDirection, limit: BandwidthLimit) {
        viewModelScope.launch {
            settingsRepository.updateSettings { current ->
                when (speedDirection) {
                    SpeedDirection.DOWNLOAD -> current.copy(defaultDownload = limit)
                    SpeedDirection.UPLOAD -> current.copy(defaultUpload = limit)
                }
            }
        }
    }
}
