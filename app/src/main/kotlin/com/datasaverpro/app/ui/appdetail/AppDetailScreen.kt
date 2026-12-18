package com.datasaverpro.app.ui.appdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.data.model.BandwidthUnit
import com.datasaverpro.app.data.model.DataSizeUnit
import com.datasaverpro.app.data.model.QuotaAction
import com.datasaverpro.app.ui.components.AppIcon
import com.datasaverpro.app.ui.components.ChoicePill
import com.datasaverpro.app.ui.components.GlassButton
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassIconButton
import com.datasaverpro.app.ui.components.GlassNumberField
import com.datasaverpro.app.ui.components.GlassSwitchRow
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.GlowButton
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.components.UsageBar
import com.datasaverpro.app.ui.components.UsageBarChart
import com.datasaverpro.app.ui.components.UsageBarDatum
import com.datasaverpro.app.ui.theme.DspColors
import com.datasaverpro.app.utils.Format
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AppDetailScreen(
    packageName: String,
    onBack: () -> Unit,
    viewModel: AppDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(packageName) { viewModel.load(packageName) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val d = state.draft

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                title = state.label.ifBlank { packageName },
                subtitle = packageName,
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                },
                actions = {
                    GlassButton(
                        text = if (state.saved) "Saved" else "Save",
                        enabled = !state.saved,
                        onClick = viewModel::save,
                    )
                },
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TodayCard(state, d)
                AccessCard(d, viewModel)
                QuotaCard(state, viewModel)
                BandwidthCard(d, viewModel)
                ConditionsCard(d, viewModel)
                ScheduleCard(d, viewModel)
                WarningCard(d, viewModel)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlowButton(
                        text = if (state.saved) "All changes saved" else "Save rule",
                        enabled = !state.saved,
                        onClick = viewModel::save,
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(text = "Clear", onClick = viewModel::deleteRule)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TodayCard(state: AppDetailUiState, d: RuleDraft) {
    GlassCard(title = "This app") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(state.packageName, state.label, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(Format.bytes(state.todayUsedBytes), style = MaterialTheme.typography.headlineSmall)
                Text("used today", style = MaterialTheme.typography.bodySmall, color = DspColors.TextSecondary)
            }
            val s = state.stat
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "↓ ${Format.bytes(s?.downloadBytes ?: 0)}  ↑ ${Format.bytes(s?.uploadBytes ?: 0)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = DspColors.TextSecondary,
                )
                if (s != null && s.active) {
                    Text("● live", style = MaterialTheme.typography.labelSmall, color = DspColors.Neon)
                }
            }
        }

        if (state.weekUsage.any { it.bytes > 0 }) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Last 7 days",
                style = MaterialTheme.typography.labelMedium,
                color = DspColors.TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            UsageBarChart(
                bars = state.weekUsage.map {
                    UsageBarDatum(
                        label = LocalDate.ofEpochDay(it.epochDay)
                            .dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        value = it.bytes,
                        valueLabel = Format.bytes(it.bytes),
                    )
                },
            )
            Text(
                "Total ${Format.bytes(state.weekUsage.sumOf { it.bytes })} in the last 7 days.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
        }

        if (d.quotaEnabled && d.quotaValue > 0) {
            val limit = d.quotaValue * d.quotaUnit.bytes
            Spacer(Modifier.height(14.dp))
            UsageBar(
                progress = state.todayUsedBytes.toFloat() / limit.coerceAtLeast(1),
                warning = state.todayUsedBytes >= limit,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${Format.bytes(state.todayUsedBytes)} of ${Format.bytes(limit)} daily allowance",
                style = MaterialTheme.typography.bodySmall,
                color = if (state.todayUsedBytes >= limit) DspColors.Error else DspColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun AccessCard(d: RuleDraft, viewModel: AppDetailViewModel) {
    GlassCard(title = "Access") {
        GlassSwitchRow(
            label = "Block all traffic",
            description = "Existing connections finish; new connections are rejected.",
            checked = d.blocked,
            onChange = { viewModel.edit { r -> r.copy(blocked = it) } },
        )
        GlassSwitchRow(
            label = "Rule enabled",
            description = "Turn off to keep the settings but stop enforcing them.",
            checked = d.enabled,
            onChange = { viewModel.edit { r -> r.copy(enabled = it) } },
        )
    }
}

@Composable
private fun QuotaCard(state: AppDetailUiState, viewModel: AppDetailViewModel) {
    val d = state.draft
    GlassCard(title = "Daily quota") {
        GlassSwitchRow(
            label = "Limit this app's data",
            description = "Resets at local midnight. Enforced on new connections.",
            checked = d.quotaEnabled,
            onChange = { viewModel.edit { r -> r.copy(quotaEnabled = it) } },
        )
        if (d.quotaEnabled) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassNumberField(
                    label = "Allowance",
                    value = d.quotaValue,
                    onChange = { v -> viewModel.edit { r -> r.copy(quotaValue = v) } },
                    modifier = Modifier.width(132.dp),
                )
                Spacer(Modifier.width(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DataSizeUnit.entries.forEach { unit ->
                        ChoicePill(
                            label = unit.label,
                            selected = d.quotaUnit == unit,
                            onClick = { viewModel.edit { r -> r.copy(quotaUnit = unit) } },
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("When exhausted", style = MaterialTheme.typography.labelMedium, color = DspColors.TextSecondary)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoicePill(
                    label = "Block new flows",
                    selected = d.quotaAction == QuotaAction.BLOCK,
                    onClick = { viewModel.edit { r -> r.copy(quotaAction = QuotaAction.BLOCK) } },
                )
                ChoicePill(
                    label = "Throttle",
                    selected = d.quotaAction == QuotaAction.THROTTLE,
                    onClick = { viewModel.edit { r -> r.copy(quotaAction = QuotaAction.THROTTLE) } },
                )
            }
            if (d.quotaAction == QuotaAction.THROTTLE) {
                Spacer(Modifier.height(10.dp))
                GlassNumberField(
                    label = "Rate",
                    value = d.quotaThrottleValue,
                    onChange = { v -> viewModel.edit { r -> r.copy(quotaThrottleValue = v) } },
                    modifier = Modifier.width(132.dp),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BandwidthUnit.entries.forEach { unit ->
                        ChoicePill(
                            label = unit.label,
                            selected = d.quotaThrottleUnit == unit,
                            onClick = { viewModel.edit { r -> r.copy(quotaThrottleUnit = unit) } },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassNumberField(
                    label = "%",
                    value = d.quotaAlertPercent.toLong(),
                    onChange = { v -> viewModel.edit { r -> r.copy(quotaAlertPercent = v.toInt()) } },
                    modifier = Modifier.width(96.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Warn at this percentage of the allowance (0 = no alert)",
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.TextSecondary,
                    modifier = Modifier.weight(1f),
                )
            }
            if (d.quotaEnabled && d.quotaValue > 0) {
                val limit = d.quotaValue * d.quotaUnit.bytes
                Spacer(Modifier.height(10.dp))
                Text(
                    "${Format.bytes(state.todayUsedBytes)} used today of ${Format.bytes(limit)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun BandwidthCard(d: RuleDraft, viewModel: AppDetailViewModel) {
    GlassCard(title = "Bandwidth limits") {
        CapEditor(
            label = "Download cap",
            enabled = d.downloadEnabled,
            value = d.downloadValue,
            unit = d.downloadUnit,
            onEnabled = { viewModel.edit { r -> r.copy(downloadEnabled = it) } },
            onValue = { v -> viewModel.edit { r -> r.copy(downloadValue = v) } },
            onUnit = { u -> viewModel.edit { r -> r.copy(downloadUnit = u) } },
        )
        Spacer(Modifier.height(10.dp))
        CapEditor(
            label = "Upload cap",
            enabled = d.uploadEnabled,
            value = d.uploadValue,
            unit = d.uploadUnit,
            onEnabled = { viewModel.edit { r -> r.copy(uploadEnabled = it) } },
            onValue = { v -> viewModel.edit { r -> r.copy(uploadValue = v) } },
            onUnit = { u -> viewModel.edit { r -> r.copy(uploadUnit = u) } },
        )
        Spacer(Modifier.height(6.dp))
        GlassSwitchRow(
            label = "Throttle in background only",
            description = "Needs usage access to detect foreground state.",
            checked = d.backgroundOnly,
            onChange = { viewModel.edit { r -> r.copy(backgroundOnly = it) } },
        )
    }
}

@Composable
private fun ConditionsCard(d: RuleDraft, viewModel: AppDetailViewModel) {
    GlassCard(title = "Conditions") {
        Text(
            "The rule applies only when ALL selected conditions hold.",
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoicePill("Wi-Fi", d.wifi, onClick = { viewModel.edit { r -> r.copy(wifi = !r.wifi) } })
            ChoicePill("Mobile", d.mobile, onClick = { viewModel.edit { r -> r.copy(mobile = !r.mobile) } })
            ChoicePill("Roaming", d.roamingOnly, onClick = { viewModel.edit { r -> r.copy(roamingOnly = !r.roamingOnly) } })
            ChoicePill("Charging", d.chargingOnly, onClick = { viewModel.edit { r -> r.copy(chargingOnly = !r.chargingOnly) } })
        }
        Spacer(Modifier.height(6.dp))
        GlassSwitchRow(
            label = "Only when battery below ${d.batteryBelow}%",
            checked = d.batteryBelowEnabled,
            onChange = { viewModel.edit { r -> r.copy(batteryBelowEnabled = it) } },
        )
    }
}

@Composable
private fun ScheduleCard(d: RuleDraft, viewModel: AppDetailViewModel) {
    GlassCard(title = "Schedule") {
        GlassSwitchRow(
            label = "Enable schedule",
            checked = d.scheduleEnabled,
            onChange = { viewModel.edit { r -> r.copy(scheduleEnabled = it) } },
        )
        if (d.scheduleEnabled) {
            Spacer(Modifier.height(8.dp))
            HourStepper("Start", d.startHour) { viewModel.edit { r -> r.copy(startHour = it) } }
            HourStepper("End", d.endHour) { viewModel.edit { r -> r.copy(endHour = it) } }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                names.forEachIndexed { index, name ->
                    val day = index + 1
                    ChoicePill(name, day in d.days, onClick = {
                        viewModel.edit { r ->
                            r.copy(days = r.days.toMutableSet().apply { if (!add(day)) remove(day) })
                        }
                    })
                }
            }
        }
    }
}

@Composable
private fun WarningCard(d: RuleDraft, viewModel: AppDetailViewModel) {
    GlassCard(title = "Usage warning") {
        GlassSwitchRow(
            label = "Warn at ${d.warnPercent}% of the active cap",
            checked = d.warnEnabled,
            onChange = { viewModel.edit { r -> r.copy(warnEnabled = it) } },
        )
    }
}

@Composable
private fun CapEditor(
    label: String,
    enabled: Boolean,
    value: Long,
    unit: BandwidthUnit,
    onEnabled: (Boolean) -> Unit,
    onValue: (Long) -> Unit,
    onUnit: (BandwidthUnit) -> Unit,
) {
    GlassSwitchRow(label = label, checked = enabled, onChange = onEnabled)
    if (enabled) {
        Spacer(Modifier.height(6.dp))
        GlassNumberField(
            label = "Rate",
            value = value,
            onChange = { onValue(it.coerceAtLeast(1)) },
            modifier = Modifier.width(132.dp),
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BandwidthUnit.entries.forEach { u ->
                ChoicePill(label = u.label, selected = unit == u, onClick = { onUnit(u) })
            }
        }
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        GlassButton(text = "−", onClick = { onChange((hour + 23) % 24) })
        Spacer(Modifier.width(8.dp))
        Text("%02d:00".format(hour), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(8.dp))
        GlassButton(text = "+", onClick = { onChange((hour + 1) % 24) })
    }
}
