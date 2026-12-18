package com.datasaverpro.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.ui.components.AppIcon
import com.datasaverpro.app.ui.components.ChoicePill
import com.datasaverpro.app.ui.components.DialogAction
import com.datasaverpro.app.ui.components.EmptyState
import com.datasaverpro.app.ui.components.GlassAlertDialog
import com.datasaverpro.app.ui.components.GlassButton
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.GradientDivider
import com.datasaverpro.app.ui.components.LabeledRow
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.components.StatTile
import com.datasaverpro.app.ui.components.UsageBar
import com.datasaverpro.app.ui.components.UsageBarChart
import com.datasaverpro.app.ui.components.UsageBarDatum
import com.datasaverpro.app.ui.theme.DspColors
import com.datasaverpro.app.utils.Format
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.snapshot
    var confirmReset by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Usage & Reports",
                subtitle = "On-device accounting · resets at midnight for quotas",
                actions = {
                    GlassButton(
                        text = "Reset",
                        icon = Icons.Outlined.RestartAlt,
                        onClick = { confirmReset = true },
                    )
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RangeFilter.entries.forEach { filter ->
                            ChoicePill(
                                label = filter.label,
                                selected = state.range == filter,
                                onClick = { viewModel.setRange(filter) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                item { RangeSummaryCard(state) }
                item { TrendChartCard(state) }
                item { TopConsumersCard(state) }
                item { PerAppStatisticsCard(state) }
                item { UsageHistoryCard(state) }

                item {
                    GlassCard(title = "Live session") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile(
                                "Downloaded",
                                Format.bytes(s.totalDownload),
                                modifier = Modifier.weight(1f),
                                accent = DspColors.Neon,
                            )
                            StatTile(
                                "Uploaded",
                                Format.bytes(s.totalUpload),
                                modifier = Modifier.weight(1f),
                                accent = DspColors.NeonBright,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Live ↓", Format.rate(s.liveDownloadBps), Modifier.weight(1f))
                            StatTile("Avg ↓", Format.rate(s.avgDownloadBps), Modifier.weight(1f))
                            StatTile("Peak ↓", Format.rate(s.peakDownloadBps), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Live ↑", Format.rate(s.liveUploadBps), Modifier.weight(1f))
                            StatTile("Avg ↑", Format.rate(s.avgUploadBps), Modifier.weight(1f))
                            StatTile("Peak ↑", Format.rate(s.peakUploadBps), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        LabeledRow("Active connections", s.activeConnections.toString())
                        LabeledRow("Throttled (session)", s.throttledConnections.toString())
                        LabeledRow("Blocked (session)", s.blockedConnections.toString())
                        LabeledRow("DNS queries", s.dnsQueries.toString())
                        LabeledRow("Avg connect latency", "${s.avgConnectLatencyMillis} ms")
                        LabeledRow("Session duration", Format.duration(s.sessionDurationMillis))
                    }
                }

                if (state.sessionApps.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Outlined.QueryStats,
                            title = "No traffic recorded yet",
                            subtitle = "Turn on the tunnel and use a controlled app.",
                            modifier = Modifier.height(220.dp),
                        )
                    }
                } else {
                    item {
                        Text(
                            "PER-APP SESSION",
                            style = MaterialTheme.typography.labelMedium,
                            color = DspColors.TextSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(state.sessionApps, key = { it.uid }) { app -> AppStatCard(app) }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }

    if (confirmReset) {
        GlassAlertDialog(
            onDismissRequest = { confirmReset = false },
            title = "Reset usage",
            text = "Reset session counters only, or permanently delete the daily usage history " +
                "used by quotas and reports. Logs are not affected.",
            confirmButton = {
                DialogAction(
                    text = "Reset session",
                    onClick = {
                        viewModel.reset()
                        confirmReset = false
                    },
                )
            },
            dismissButton = {
                Row {
                    DialogAction(
                        text = "Clear history",
                        onClick = {
                            viewModel.clearHistory()
                            confirmReset = false
                        },
                        color = DspColors.Error,
                    )
                    DialogAction(
                        text = "Cancel",
                        onClick = { confirmReset = false },
                        color = DspColors.TextSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun RangeSummaryCard(state: StatsUiState) {
    val title = when (state.range) {
        RangeFilter.DAILY -> "Today"
        RangeFilter.WEEKLY -> "Last 7 days"
        RangeFilter.MONTHLY -> "Last 30 days"
    }
    GlassCard(title = title) {
        Text(
            Format.bytes(state.rangeTotalBytes),
            style = MaterialTheme.typography.displayMedium,
            color = DspColors.TextPrimary,
            maxLines = 1,
        )
        Text(
            "Total across all controlled apps",
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                label = "Download",
                value = Format.bytes(state.rangeDownloadBytes),
                modifier = Modifier.weight(1f),
                accent = DspColors.Neon,
            )
            StatTile(
                label = "Upload",
                value = Format.bytes(state.rangeUploadBytes),
                modifier = Modifier.weight(1f),
                accent = DspColors.NeonBright,
            )
            StatTile(
                label = "Apps",
                value = state.rangeApps.size.toString(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TrendChartCard(state: StatsUiState) {
    val monthly = state.range == RangeFilter.MONTHLY
    GlassCard(title = if (monthly) "Last 30 days" else "Daily trend") {
        if (state.chartDays.all { it.totalBytes == 0L }) {
            Text(
                "Nothing recorded yet. Daily totals are persisted while the tunnel runs.",
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
            )
        } else {
            UsageBarChart(
                bars = state.chartDays.map { day ->
                    val date = LocalDate.ofEpochDay(day.epochDay)
                    UsageBarDatum(
                        label = if (monthly) {
                            ""
                        } else {
                            date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                        },
                        value = day.totalBytes,
                        valueLabel = Format.bytes(day.totalBytes),
                    )
                },
            )
            Spacer(Modifier.height(6.dp))
            if (monthly) {
                Text(
                    "Oldest to newest · today is highlighted",
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.TextSecondary,
                )
                Spacer(Modifier.height(2.dp))
            }
            val formatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
            val alternative = state.chartDays
                .filter { it.totalBytes > 0L }
                .joinToString(", ") { day ->
                    "${LocalDate.ofEpochDay(day.epochDay).format(formatter)} ${Format.bytes(day.totalBytes)}"
                }
            Text(
                "Daily totals: $alternative",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun TopConsumersCard(state: StatsUiState) {
    GlassCard(title = "Top Data Consumers") {
        if (state.topConsumers.isEmpty()) {
            Text(
                "No usage recorded in this range yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
            )
        } else {
            state.topConsumers.forEachIndexed { index, app ->
                if (index > 0) Spacer(Modifier.height(6.dp))
                val share = if (state.rangeTotalBytes > 0L) {
                    (app.totalBytes.toDouble() / state.rangeTotalBytes.toDouble()).toFloat()
                } else {
                    0f
                }
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.packageName, app.label, size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "↓ ${Format.bytes(app.downloadBytes)} · ↑ ${Format.bytes(app.uploadBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DspColors.TextSecondary,
                                maxLines = 1,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Format.bytes(app.totalBytes),
                                style = MaterialTheme.typography.labelMedium,
                                color = DspColors.TextPrimary,
                            )
                            Text(
                                "${(share * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = DspColors.TextSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    UsageBar(progress = share)
                }
            }
        }
    }
}

@Composable
private fun PerAppStatisticsCard(state: StatsUiState) {
    GlassCard(title = "Per-App Statistics") {
        if (state.rangeApps.isEmpty()) {
            Text(
                "No per-app usage recorded in this range yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
            )
        } else {
            state.rangeApps.forEachIndexed { index, app ->
                if (index > 0) GradientDivider()
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.packageName, app.label, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "↓ ${Format.bytes(app.downloadBytes)} · ↑ ${Format.bytes(app.uploadBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DspColors.TextSecondary,
                                maxLines = 1,
                            )
                        }
                        Text(
                            Format.bytes(app.totalBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = DspColors.TextPrimary,
                        )
                    }
                    val quota = app.quotaBytes
                    if (quota != null && quota > 0) {
                        Spacer(Modifier.height(6.dp))
                        if (state.range == RangeFilter.DAILY) {
                            UsageBar(
                                progress = app.totalBytes.toFloat() / quota.toFloat(),
                                warning = app.totalBytes >= quota,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Daily quota ${Format.bytes(quota)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (app.totalBytes >= quota) DspColors.Warning else DspColors.TextSecondary,
                            )
                        } else {
                            Text(
                                "Daily quota ${Format.bytes(quota)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DspColors.TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageHistoryCard(state: StatsUiState) {
    GlassCard(title = "Usage History") {
        if (state.historyDays.isEmpty()) {
            Text(
                "No daily history yet. Totals appear after the tunnel records usage.",
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
            )
        } else {
            state.historyDays.forEachIndexed { index, day ->
                if (index > 0) GradientDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            historyDayLabel(day.epochDay),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DspColors.TextPrimary,
                        )
                        Text(
                            "↓ ${Format.bytes(day.downloadBytes)} · ↑ ${Format.bytes(day.uploadBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DspColors.TextSecondary,
                        )
                    }
                    Text(
                        Format.bytes(day.totalBytes),
                        style = MaterialTheme.typography.labelMedium,
                        color = DspColors.TextPrimary,
                    )
                }
            }
        }
    }
}

private fun historyDayLabel(epochDay: Long): String {
    val today = LocalDate.now().toEpochDay()
    return when (epochDay) {
        today -> "Today"
        today - 1 -> "Yesterday"
        else -> LocalDate.ofEpochDay(epochDay)
            .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }
}

@Composable
private fun AppStatCard(app: AppStatRow) {
    GlassCard {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (app.packageName != null) {
                AppIcon(app.packageName, app.label, size = 34.dp)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                app.label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (app.active) {
                Text("● live", color = DspColors.Neon, style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("↓ total", Format.bytes(app.downloadBytes), Modifier.weight(1f), accent = DspColors.Neon)
            StatTile("↑ total", Format.bytes(app.uploadBytes), Modifier.weight(1f), accent = DspColors.NeonBright)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("↓ live", Format.rate(app.liveDownloadBps), Modifier.weight(1f))
            StatTile("↑ live", Format.rate(app.liveUploadBps), Modifier.weight(1f))
        }
    }
}
