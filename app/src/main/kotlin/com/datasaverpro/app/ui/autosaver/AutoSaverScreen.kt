package com.datasaverpro.app.ui.autosaver

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.data.model.RuleAction
import com.datasaverpro.app.rules.defaultAction
import com.datasaverpro.app.ui.components.AppIcon
import com.datasaverpro.app.ui.components.GlassButton
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassIconButton
import com.datasaverpro.app.ui.components.GlassSwitchRow
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.GradientDivider
import com.datasaverpro.app.ui.components.IconBadge
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.components.StatTile
import com.datasaverpro.app.ui.components.StatusDot
import com.datasaverpro.app.ui.components.UsageBar
import com.datasaverpro.app.ui.navigation.AppActions
import com.datasaverpro.app.ui.theme.DspColors
import com.datasaverpro.app.utils.Format

@Composable
fun AutoSaverScreen(
    actions: AppActions,
    onBack: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenApp: (String) -> Unit,
    viewModel: AutoSaverViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Auto Saver",
                subtitle = "Automations for background data and limits",
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { AutoSaverHeroCard(state = state) }

                item {
                    BackgroundBlockingCard(
                        state = state,
                        onDataSaverChange = viewModel::setDataSaver,
                        onGrantUsageAccess = actions.requestUsageAccess,
                    )
                }

                item { SmartRestrictionCard(state = state, onOpenApps = onOpenApps) }

                item {
                    LowDataModeCard(
                        state = state,
                        onLowDataModeChange = viewModel::setLowDataMode,
                    )
                }

                item {
                    DataLimitAlertsCard(
                        state = state,
                        onQuotaAlertsChange = viewModel::setQuotaAlerts,
                        onOpenApps = onOpenApps,
                        onRequestNotifications = actions.requestNotifications,
                    )
                }

                item {
                    SchedulingCard(
                        schedules = state.schedules,
                        onOpenApps = onOpenApps,
                        onOpenApp = onOpenApp,
                    )
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun AutoSaverHeroCard(state: AutoSaverUiState) {
    GlassCard(title = "Smart Auto Saver") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.DataSaverOn, DspColors.Neon, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${state.automationsActive} of 4 automations active",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (state.tunnelActive) {
                        "Tunnel active · ${state.status.controlledAppCount} app(s) controlled"
                    } else {
                        "Tunnel off — automations take effect once protection starts."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        UsageBar(progress = state.automationsActive / 4f)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusDot(
                active = state.tunnelActive,
                label = if (state.tunnelActive) "Tunnel ON" else "Tunnel OFF",
            )
            StatusDot(
                active = state.device.usageAccessGranted,
                label = if (state.device.usageAccessGranted) "Usage access" else "No usage access",
            )
        }
    }
}

@Composable
private fun BackgroundBlockingCard(
    state: AutoSaverUiState,
    onDataSaverChange: (Boolean) -> Unit,
    onGrantUsageAccess: () -> Unit,
) {
    GlassCard(title = "Background Data Blocking") {
        GlassSwitchRow(
            label = "Block background data",
            description = "Blocks background traffic for controlled apps without an active rule.",
            checked = state.settings.dataSaverEnabled,
            onChange = onDataSaverChange,
        )
        if (!state.device.usageAccessGranted) {
            Spacer(Modifier.height(8.dp))
            if (state.settings.dataSaverEnabled) {
                WarningRow("Usage Access is required. Blocking stays inactive until it is granted.")
            } else {
                Text(
                    "Requires Usage Access to detect when apps are in the background.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.TextSecondary,
                )
            }
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Grant usage access",
                icon = Icons.Outlined.Visibility,
                onClick = onGrantUsageAccess,
            )
        }
    }
}

@Composable
private fun SmartRestrictionCard(
    state: AutoSaverUiState,
    onOpenApps: () -> Unit,
) {
    GlassCard(title = "Smart App Restriction") {
        Text(
            "Summary of the per-app rules enforced for apps routed through the tunnel.",
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                label = "Blocked",
                value = state.blockedCount.toString(),
                modifier = Modifier.weight(1f),
                accent = if (state.blockedCount > 0) DspColors.Warning else null,
            )
            StatTile(
                label = "Capped",
                value = state.cappedCount.toString(),
                modifier = Modifier.weight(1f),
                accent = if (state.cappedCount > 0) DspColors.Neon else null,
            )
            StatTile(
                label = "Quota",
                value = state.quotaLimitedCount.toString(),
                modifier = Modifier.weight(1f),
                accent = if (state.quotaLimitedCount > 0) DspColors.NeonSoft else null,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Rules are managed per app: open any app to block it, cap its speed, or set a daily quota.",
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        GlassButton(
            text = "Review apps",
            icon = Icons.Outlined.Apps,
            onClick = onOpenApps,
        )
    }
}

@Composable
private fun LowDataModeCard(
    state: AutoSaverUiState,
    onLowDataModeChange: (Boolean) -> Unit,
) {
    GlassCard(title = "Low Data Mode") {
        GlassSwitchRow(
            label = "Low Data Mode",
            description = "Caps controlled apps without an active rule to conservative speeds.",
            checked = state.settings.lowDataModeEnabled,
            onChange = onLowDataModeChange,
        )
        Spacer(Modifier.height(6.dp))
        if (state.settings.lowDataModeEnabled) {
            val throttle = state.settings.defaultAction() as? RuleAction.Throttle
            val down = throttle?.download?.let { Format.bandwidthLimit(it) } ?: "Unlimited"
            val up = throttle?.upload?.let { Format.bandwidthLimit(it) } ?: "Unlimited"
            Text(
                "Effective fallback caps: ↓ $down · ↑ $up. Stricter caps set in Speed Limiter still apply.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.NeonSoft,
            )
        } else {
            Text(
                "When enabled, fallback caps are limited to at most 1 Mbps download and 512 kbps upload.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun DataLimitAlertsCard(
    state: AutoSaverUiState,
    onQuotaAlertsChange: (Boolean) -> Unit,
    onOpenApps: () -> Unit,
    onRequestNotifications: () -> Unit,
) {
    GlassCard(title = "Data Limit Alerts") {
        GlassSwitchRow(
            label = "Quota alerts",
            description = if (state.quotaAppCount > 0) {
                "${state.quotaAppCount} app daily quota(s) configured."
            } else {
                "No daily quotas configured yet."
            },
            checked = state.settings.quotaAlertsEnabled,
            onChange = onQuotaAlertsChange,
        )
        if (state.quotaAppCount == 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Add a daily quota to an app so there is something to alert on. Quota enforcement still works without alerts.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Set quotas",
                icon = Icons.Outlined.Apps,
                onClick = onOpenApps,
            )
        }
        if (!state.notificationsAllowed) {
            Spacer(Modifier.height(8.dp))
            WarningRow("Notifications are blocked by the system, so data limit alerts cannot appear.")
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Allow notifications",
                icon = Icons.Outlined.NotificationsActive,
                onClick = onRequestNotifications,
            )
        } else if (state.settings.quotaAlertsEnabled && state.quotaAppCount > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Alerts are posted as on-device notifications at the configured thresholds. " +
                    "Quota enforcement is never disabled by this switch.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun SchedulingCard(
    schedules: List<ScheduleRow>,
    onOpenApps: () -> Unit,
    onOpenApp: (String) -> Unit,
) {
    GlassCard(title = "Automatic Scheduling") {
        if (schedules.isEmpty()) {
            Text(
                "No schedules configured. Add a schedule in an app rule to throttle or block it during specific hours and days.",
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
            )
        } else {
            Text(
                "${schedules.size} active app schedule(s). Tap an app to edit its rule.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            schedules.forEachIndexed { index, row ->
                if (index > 0) GradientDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApp(row.packageName) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(row.packageName, row.label, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            row.label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${row.hours} · ${row.days}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DspColors.TextSecondary,
                            maxLines = 2,
                        )
                    }
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = DspColors.TextSecondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(
            text = if (schedules.isEmpty()) "Set up a schedule" else "Manage schedules",
            icon = Icons.Outlined.Apps,
            onClick = onOpenApps,
        )
    }
}

@Composable
private fun WarningRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.Warning,
            contentDescription = null,
            tint = DspColors.Warning,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.Warning,
            modifier = Modifier.weight(1f),
        )
    }
}
