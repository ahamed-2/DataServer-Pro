package com.datasaverpro.app.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.data.model.AppRule
import com.datasaverpro.app.data.model.InstalledApp
import com.datasaverpro.app.data.model.SelectionMode
import com.datasaverpro.app.repository.AppSelectionRepository
import com.datasaverpro.app.repository.InstalledAppsRepository
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.repository.UsageHistoryRepository
import com.datasaverpro.app.service.VpnController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AppFilter(val label: String) {
    ALL("All"),
    ALLOWED("Allowed"),
    BLOCKED("Blocked"),
}

data class AppRowUi(
    val app: InstalledApp,
    /** Membership in the persisted selected set. */
    val selected: Boolean,
    /** True when the current selection mode routes this app into the tunnel. */
    val routed: Boolean,
    /** Effective internet block: routed + enabled rule with blocked = true. */
    val blocked: Boolean,
    val uploadBytes: Long = 0,
    val downloadBytes: Long = 0,
) {
    val totalBytes: Long get() = uploadBytes + downloadBytes
}

data class AppsUiState(
    val apps: List<AppRowUi> = emptyList(),
    val query: String = "",
    val includeSystem: Boolean = false,
    val filter: AppFilter = AppFilter.ALL,
    val loading: Boolean = true,
    val pendingRestart: Boolean = false,
    val tunnelActive: Boolean = false,
    val routedCount: Int = 0,
    val totalCount: Int = 0,
)

@HiltViewModel
class AppSelectionViewModel @Inject constructor(
    private val installedApps: InstalledAppsRepository,
    private val selectionRepository: AppSelectionRepository,
    private val settingsRepository: SettingsRepository,
    private val usageHistory: UsageHistoryRepository,
    private val controller: VpnController,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(AppFilter.ALL)
    private val includeSystem = MutableStateFlow(false)
    private val allApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val loading = MutableStateFlow(true)
    private val pendingRestart = MutableStateFlow(false)

    private val usageByPackage = usageHistory.observeDay().map { rows ->
        rows.groupBy { it.packageName }.mapValues { (_, entries) ->
            UsageTotals(
                upload = entries.sumOf { it.uploadBytes },
                download = entries.sumOf { it.downloadBytes },
            )
        }
    }

    private val filters = combine(query, filter, includeSystem) { q, f, sys ->
        FilterState(q, f, sys)
    }

    private val config = combine(
        selectionRepository.selectedPackages,
        settingsRepository.settings,
        settingsRepository.rules,
    ) { selected, settings, rules ->
        ConfigState(selected, settings.selectionMode, rules)
    }

    private val rowsFlow = combine(allApps, filters, config, usageByPackage, loading) { apps, f, c, usage, isLoading ->
        val rows = apps.map { app ->
            val selected = app.packageName in c.selected
            val routed = when (c.selectionMode) {
                SelectionMode.ONLY_SELECTED -> selected
                SelectionMode.ALL_EXCEPT -> !selected
            }
            val rule = c.rules[app.packageName]
            val blocked = routed && rule != null && rule.enabled && rule.blocked
            val used = usage[app.packageName]
            AppRowUi(
                app = app,
                selected = selected,
                routed = routed,
                blocked = blocked,
                uploadBytes = used?.upload ?: 0L,
                downloadBytes = used?.download ?: 0L,
            )
        }
        val filtered = rows.filter { row ->
            val queryOk = f.query.isBlank() ||
                row.app.label.contains(f.query, ignoreCase = true) ||
                row.app.packageName.contains(f.query, ignoreCase = true)
            val filterOk = when (f.filter) {
                AppFilter.ALL -> true
                AppFilter.ALLOWED -> !row.blocked
                AppFilter.BLOCKED -> row.blocked
            }
            queryOk && filterOk
        }
        RowsState(
            rows = filtered,
            loading = isLoading,
            query = f.query,
            filter = f.filter,
            includeSystem = f.includeSystem,
            routedCount = rows.count { it.routed },
            totalCount = rows.size,
        )
    }

    init {
        reload()
        viewModelScope.launch {
            controller.status.collect { status ->
                if (!status.isActive) pendingRestart.value = false
            }
        }
    }

    val uiState: StateFlow<AppsUiState> = combine(
        rowsFlow,
        controller.status,
        pendingRestart,
    ) { rows, status, pending ->
        AppsUiState(
            apps = rows.rows,
            query = rows.query,
            includeSystem = rows.includeSystem,
            filter = rows.filter,
            loading = rows.loading,
            pendingRestart = pending && status.isActive,
            tunnelActive = status.isActive,
            routedCount = rows.routedCount,
            totalCount = rows.totalCount,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppsUiState())

    fun setQuery(q: String) { query.value = q }

    fun setFilter(value: AppFilter) { filter.value = value }

    fun setIncludeSystem(value: Boolean) {
        includeSystem.value = value
        reload()
    }

    /**
     * Route or un-route an app through the tunnel. In ONLY_SELECTED mode a
     * routed app is in the selected set; in ALL_EXCEPT mode it is not.
     */
    fun setRouted(packageName: String, routed: Boolean) {
        viewModelScope.launch {
            val mode = settingsRepository.current().selectionMode
            val selectedNow = selectionRepository.current()
            val currentlyRouted = when (mode) {
                SelectionMode.ONLY_SELECTED -> packageName in selectedNow
                SelectionMode.ALL_EXCEPT -> packageName !in selectedNow
            }
            if (currentlyRouted == routed) return@launch
            val selectedValue = when (mode) {
                SelectionMode.ONLY_SELECTED -> routed
                SelectionMode.ALL_EXCEPT -> !routed
            }
            selectionRepository.setSelected(packageName, selectedValue)
            if (controller.status.value.isActive) pendingRestart.value = true
        }
    }

    /**
     * Allow or block internet for an app. Blocking auto-routes the app under the
     * current selection mode so the rule actually takes effect in the engine.
     */
    fun setBlocked(packageName: String, blocked: Boolean) {
        viewModelScope.launch {
            if (blocked) {
                val mode = settingsRepository.current().selectionMode
                val selectedNow = selectionRepository.current()
                val currentlyRouted = when (mode) {
                    SelectionMode.ONLY_SELECTED -> packageName in selectedNow
                    SelectionMode.ALL_EXCEPT -> packageName !in selectedNow
                }
                if (!currentlyRouted) {
                    val selectedValue = mode == SelectionMode.ONLY_SELECTED
                    selectionRepository.setSelected(packageName, selectedValue)
                    if (controller.status.value.isActive) pendingRestart.value = true
                }
                val existing = settingsRepository.currentRules()[packageName]
                val updated = (existing ?: AppRule(packageName = packageName)).copy(
                    enabled = true,
                    blocked = true,
                )
                settingsRepository.upsertRule(updated)
            } else {
                val existing = settingsRepository.currentRules()[packageName] ?: return@launch
                if (!existing.blocked) return@launch
                settingsRepository.upsertRule(existing.copy(blocked = false))
            }
        }
    }

    /** Rebuild the tunnel so the new allow/deny list takes effect. */
    fun applyChanges() {
        controller.restart()
        pendingRestart.value = false
    }

    private fun reload() {
        viewModelScope.launch {
            loading.value = true
            allApps.value = installedApps.listUserApps(includeSystem = includeSystem.value)
            loading.value = false
        }
    }

    private data class UsageTotals(val upload: Long, val download: Long)
    private data class FilterState(val query: String, val filter: AppFilter, val includeSystem: Boolean)
    private data class ConfigState(
        val selected: Set<String>,
        val selectionMode: SelectionMode,
        val rules: Map<String, AppRule>,
    )
    private data class RowsState(
        val rows: List<AppRowUi>,
        val loading: Boolean,
        val query: String,
        val filter: AppFilter,
        val includeSystem: Boolean,
        val routedCount: Int,
        val totalCount: Int,
    )
}
