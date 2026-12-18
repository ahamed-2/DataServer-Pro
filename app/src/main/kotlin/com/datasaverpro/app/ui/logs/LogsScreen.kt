package com.datasaverpro.app.ui.logs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.log.LogEvent
import com.datasaverpro.app.log.LogLevel
import com.datasaverpro.app.ui.components.ChoicePill
import com.datasaverpro.app.ui.components.DialogAction
import com.datasaverpro.app.ui.components.EmptyState
import com.datasaverpro.app.ui.components.GlassAlertDialog
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassIconButton
import com.datasaverpro.app.ui.components.GlassTextField
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.navigation.AppActions
import com.datasaverpro.app.ui.theme.DspColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsScreen(
    actions: AppActions,
    onBack: () -> Unit,
    viewModel: LogsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Logs",
                subtitle = "Bounded, on-device event history",
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                },
                actions = {
                    GlassIconButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = "Export logs",
                        onClick = { viewModel.export(actions.exportLogs) },
                    )
                    GlassIconButton(
                        icon = Icons.Outlined.Delete,
                        contentDescription = "Clear logs",
                        onClick = { confirmClear = true },
                        tint = DspColors.Error,
                    )
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LogLevel.entries.forEach { level ->
                    ChoicePill(
                        label = level.name,
                        selected = state.minLevel == level,
                        onClick = { viewModel.setMinLevel(level) },
                    )
                }
            }

            GlassTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = "Filter logs",
                leadingIcon = Icons.Outlined.Search,
            )

            if (state.entries.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Article,
                    title = "No log entries yet",
                    subtitle = "Events appear here as the tunnel runs.",
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.entries) { entry ->
                        GlassCard {
                            LogRow(entry)
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        GlassAlertDialog(
            onDismissRequest = { confirmClear = false },
            title = "Clear all logs?",
            text = "This permanently deletes the persisted event history. Usage accounting is not affected.",
            confirmButton = {
                DialogAction(
                    text = "Clear",
                    color = DspColors.Error,
                    onClick = {
                        viewModel.clear()
                        confirmClear = false
                    },
                )
            },
            dismissButton = {
                DialogAction(
                    text = "Cancel",
                    color = DspColors.TextSecondary,
                    onClick = { confirmClear = false },
                )
            },
        )
    }
}

private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

@Composable
private fun LogRow(entry: LogEvent) {
    val color = when (entry.level) {
        LogLevel.ERROR -> DspColors.Error
        LogLevel.WARNING -> DspColors.Warning
        LogLevel.INFO -> DspColors.TextPrimary
        LogLevel.DEBUG -> DspColors.TextSecondary
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            "${timeFormat.format(Date(entry.timestampMillis))}  ${entry.level.name.take(1)}/${entry.category.name}",
            style = MaterialTheme.typography.labelSmall,
            color = DspColors.TextSecondary,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            entry.message + (entry.packageName?.let { "  ($it)" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            fontFamily = FontFamily.Monospace,
        )
    }
}
