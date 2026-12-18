package com.datasaverpro.app.ui.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.datasaverpro.app.log.LogEvent
import com.datasaverpro.app.log.LogLevel
import com.datasaverpro.app.log.Logger
import com.datasaverpro.app.repository.LogRepository
import com.datasaverpro.app.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LogsUiState(
    val entries: List<LogEvent> = emptyList(),
    val minLevel: LogLevel = LogLevel.INFO,
    val query: String = "",
)

@HiltViewModel
class LogsViewModel @Inject constructor(
    private val logRepository: LogRepository,
    private val settingsRepository: SettingsRepository,
    private val logger: Logger,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<LogsUiState> = combine(
        logRepository.recent(1000), settingsRepository.settings, query,
    ) { entries, settings, q ->
        val level = LogLevel.entries.getOrElse(settings.logLevel) { LogLevel.INFO }
        val filtered = entries.filter { e ->
            e.level.ordinal >= level.ordinal &&
                (q.isBlank() || e.message.contains(q, ignoreCase = true) || e.category.name.contains(q, ignoreCase = true))
        }
        LogsUiState(filtered, level, q)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogsUiState())

    fun setMinLevel(level: LogLevel) {
        logger.setMinLevel(level)
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(logLevel = level.ordinal) } }
    }

    fun setQuery(q: String) { query.value = q }

    fun clear() {
        viewModelScope.launch { logRepository.clear() }
    }

    /** Build the export text off the main thread and hand it to the share sheet. */
    fun export(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(logger.exportText()) }
    }
}
