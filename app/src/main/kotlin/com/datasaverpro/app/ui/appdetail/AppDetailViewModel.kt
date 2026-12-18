package com.datasaverpro.app.ui.appdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.repository.UsageHistoryRepository
import com.datasaverpro.app.stats.AppStat
import com.datasaverpro.app.stats.StatsCollector
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** One day in the per-app usage strip. */
data class DayUsage(val epochDay: Long, val bytes: Long)

data class AppDetailUiState(
    val packageName: String = "",
    val label: String = "",
    val draft: RuleDraft = RuleDraft(""),
    val stat: AppStat? = null,
    val saved: Boolean = true,
    val todayUsedBytes: Long = 0,
    val weekUsage: List<DayUsage> = emptyList(),
)

@HiltViewModel
class AppDetailViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val appInfo: AppInfoLookup,
    private val statsCollector: StatsCollector,
    private val usageHistory: UsageHistoryRepository,
) : ViewModel() {

    private val packageName = MutableStateFlow("")
    private val draft = MutableStateFlow(RuleDraft(""))
    private val saved = MutableStateFlow(true)

    private val statFlow = combine(packageName, statsCollector.snapshot) { pkg, snap ->
        val uid = appInfo.uidForPackage(pkg)
        snap.perApp.firstOrNull { it.uid == uid }
    }

    private val usageFlow = combine(packageName, usageHistory.observeRecent(7)) { pkg, rows ->
        val today = LocalDate.now().toEpochDay()
        val byDay = rows
            .filter { it.packageName == pkg }
            .groupBy { it.epochDay }
            .mapValues { entry -> entry.value.sumOf { it.totalBytes } }
        UsageSlice(
            todayUsed = byDay[today] ?: 0L,
            days = (6 downTo 0).map { offset ->
                val day = today - offset
                DayUsage(day, byDay[day] ?: 0L)
            },
        )
    }

    val uiState: StateFlow<AppDetailUiState> =
        combine(packageName, draft, saved, statFlow, usageFlow) { pkg, d, isSaved, stat, usage ->
            AppDetailUiState(
                packageName = pkg,
                label = if (pkg.isBlank()) "" else appInfo.labelForPackage(pkg),
                draft = d,
                stat = stat,
                saved = isSaved,
                todayUsedBytes = usage.todayUsed,
                weekUsage = usage.days,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDetailUiState())

    fun load(pkg: String) {
        packageName.value = pkg
        viewModelScope.launch {
            val rule = settingsRepository.rules.first()[pkg]
            draft.value = RuleDraft.from(pkg, rule)
            saved.value = true
        }
    }

    fun edit(transform: (RuleDraft) -> RuleDraft) {
        draft.value = transform(draft.value)
        saved.value = false
    }

    fun save() {
        viewModelScope.launch {
            settingsRepository.upsertRule(draft.value.toAppRule())
            saved.value = true
        }
    }

    fun deleteRule() {
        viewModelScope.launch {
            settingsRepository.removeRule(packageName.value)
            draft.value = RuleDraft(packageName.value)
            saved.value = true
        }
    }

    private data class UsageSlice(val todayUsed: Long, val days: List<DayUsage>)
}
