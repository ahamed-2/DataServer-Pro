package com.datasaverpro.app.ui.dashboard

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
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.BuildConfig
import com.datasaverpro.app.data.model.SelectionMode
import com.datasaverpro.app.service.TunnelState
import com.datasaverpro.app.ui.components.AppIcon
import com.datasaverpro.app.ui.components.CircularGauge
import com.datasaverpro.app.ui.components.FeatureTile
import com.datasaverpro.app.ui.components.GlassButton
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassSwitchRow
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.GlowButton
import com.datasaverpro.app.ui.components.IconBadge
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.components.StatTile
import com.datasaverpro.app.ui.components.StatusDot
import com.datasaverpro.app.ui.components.StatusOrb
import com.datasaverpro.app.ui.components.UsageBar
import com.datasaverpro.app.ui.navigation.AppActions
import com.datasaverpro.app.ui.theme.DspColors
import com.datasaverpro.app.utils.Format

@Composable
fun DashboardScreen(
    actions: AppActions,
    onOpenApps: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAutoSaver: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApp: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(
        state.device.usageAccessGranted,
        state.running,
        state.todayTotalBytes,
        state.deviceTraffic.loaded,
    ) {
        if (state.device.usageAccessGranted) viewModel.refreshDeviceTraffic()
    }

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Data Saver Pro",
                subtitle = if (state.running) "Protection active" else "Protection is off",
                actions = {
                    StatusDot(
                        active = state.running,
                        label = when (state.status.state) {
                            TunnelState.RUNNING -> "ON"
                            TunnelState.PAUSED -> "PAUSED"
                            TunnelState.STARTING -> "STARTING"
                            TunnelState.ERROR -> "ERROR"
                            TunnelState.REVOKED -> "REVOKED"
                            TunnelState.STOPPED -> "OFF"
                        },
                    )
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { UsageSummaryCard(state = state, onOpenApps = onOpenApps) }

                item { ProtectionCard(state = state, actions = actions, onPauseResume = viewModel::pauseResume) }

                if (!BuildConfig.USE_NETSTACK) {
                    item { EngineNotice() }
                }

                item { DeviceTrafficSection(state = state) }

                if (!state.device.usageAccessGranted) {
                    item {
                        SetupCard(
                            icon = Icons.Outlined.Visibility,
                            title = "Enable usage access",
                            body = "Smart Data Saver, background-only rules and device data usage need Usage Access. " +
                                "Everything else works without it.",
                            buttonText = "Grant usage access",
                            onClick = actions.requestUsageAccess,
                        )
                    }
                }

                if (!state.ignoringBatteryOptimizations) {
                    item {
                        SetupCard(
                            icon = Icons.Outlined.BatteryAlert,
                            title = "Keep protection alive",
                            body = "Exempt Data Saver Pro from battery optimization so aggressive Doze " +
                                "does not stop the tunnel. Some vendors need an extra auto-start step.",
                            buttonText = "Fix battery settings",
                            onClick = actions.requestBatteryExemption,
                            secondaryText = "Vendor settings",
                            onSecondary = actions.openVendorSettings,
                        )
                    }
                }

                item {
                    SmartDataSaverCard(
                        state = state,
                        viewModel = viewModel,
                        actions = actions,
                        onOpenApps = onOpenApps,
                    )
                }

                item { TodayAppsCard(state = state, onOpenApp = onOpenApp, onOpenUsage = onOpenUsage) }

                item {
                    FeatureGrid(
                        onOpenApps = onOpenApps,
                        onOpenSpeed = onOpenSpeed,
                        onOpenAutoSaver = onOpenAutoSaver,
                        onOpenUsage = onOpenUsage,
                        onOpenLogs = onOpenLogs,
                        onOpenSettings = onOpenSettings,
                    )
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun UsageSummaryCard(
    state: DashboardUiState,
    onOpenApps: () -> Unit,
) {
    val budget = state.budgetTotalBytes
    val progress = if (budget != null && budget > 0) {
        state.todayTotalBytes.toFloat() / budget.toFloat()
    } else {
        0f
    }
    val budgetReached = budget != null && state.todayTotalBytes >= budget

    GlassCard(title = "Today's data usage") {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularGauge(
                progress = progress,
                size = 220.dp,
                warning = budgetReached,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = DspColors.TextSecondary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        Format.bytes(state.todayTotalBytes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (budgetReached) DspColors.Warning else DspColors.TextPrimary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (budget != null) "of ${Format.bytes(budget)} budget" else "No budget set",
                        style = MaterialTheme.typography.bodySmall,
                        color = DspColors.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                label = "Download",
                value = Format.bytes(state.todayDownloadBytes),
                modifier = Modifier.weight(1f),
                accent = DspColors.Neon,
            )
            StatTile(
                label = "Upload",
                value = Format.bytes(state.todayUploadBytes),
                modifier = Modifier.weight(1f),
                accent = DspColors.NeonBright,
            )
            StatTile(
                label = "Quota apps",
                value = state.budgetAppCount.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        if (budget == null) {
            Text(
                "No data budget is set. Add daily quotas in App Control to turn the ring into a budget tracker.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
            Spacer(Modifier.height(10.dp))
            GlassButton(
                text = "Set app budgets",
                icon = Icons.Outlined.Apps,
                onClick = onOpenApps,
            )
        } else {
            val warning = budgetReached || state.quotaAlerts > 0
            Text(
                when {
                    budgetReached -> "Daily budget reached — review your apps."
                    state.quotaAlerts > 0 -> "${state.quotaAlerts} app(s) at their daily quota."
                    else -> "Budget across ${state.budgetAppCount} enabled per-app daily quota(s)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (warning) DspColors.Warning else DspColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun ProtectionCard(
    state: DashboardUiState,
    actions: AppActions,
    onPauseResume: () -> Unit,
) {
    GlassCard(title = "Protection") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusOrb(active = state.running, size = 96.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when (state.status.state) {
                        TunnelState.RUNNING -> "Protected"
                        TunnelState.PAUSED -> "Paused"
                        TunnelState.STARTING -> "Starting…"
                        TunnelState.ERROR -> "Error"
                        TunnelState.REVOKED -> "Consent revoked"
                        TunnelState.STOPPED -> "Off"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.running) DspColors.TextPrimary else DspColors.TextSecondary,
                )
                val message = state.status.message
                Text(
                    when {
                        message != null -> message
                        state.running -> "Session ${Format.duration(state.stats.sessionDurationMillis)} · on-device"
                        else -> "Your traffic stays on-device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (message != null) DspColors.Error else DspColors.TextSecondary,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                "Download",
                Format.rate(state.stats.liveDownloadBps),
                modifier = Modifier.weight(1f),
                accent = DspColors.Neon,
            )
            StatTile(
                "Upload",
                Format.rate(state.stats.liveUploadBps),
                modifier = Modifier.weight(1f),
                accent = DspColors.NeonBright,
            )
            StatTile(
                "Connections",
                state.stats.activeConnections.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(16.dp))
        if (state.running) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val paused = state.status.state == TunnelState.PAUSED
                GlassButton(
                    text = if (paused) "Resume" else "Pause",
                    icon = if (paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    onClick = onPauseResume,
                    modifier = Modifier.weight(1f),
                )
                GlowButton(
                    text = "Stop",
                    icon = Icons.Outlined.PowerSettingsNew,
                    onClick = { actions.toggleVpn(false) },
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            GlowButton(
                text = "Start protection",
                icon = Icons.Outlined.PowerSettingsNew,
                onClick = { actions.toggleVpn(true) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EngineNotice() {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.Warning, DspColors.Warning)
            Spacer(Modifier.width(12.dp))
            Text(
                "Development engine",
                style = MaterialTheme.typography.titleMedium,
                color = DspColors.Warning,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "This build uses the loopback engine and does NOT forward traffic upstream. " +
                "Controlled apps lose connectivity while the tunnel is on — that is the engine, " +
                "not a throttling bug. Build the netstack AAR and pass -Pdatasaver.netstack=true " +
                "for a real, installable data saver.",
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
    }
}

@Composable
private fun DeviceTrafficSection(state: DashboardUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeviceTrafficCard(
                title = "Mobile Data",
                icon = Icons.Outlined.SignalCellularAlt,
                bytes = state.deviceTraffic.mobileBytes,
                state = state,
                modifier = Modifier.weight(1f),
            )
            DeviceTrafficCard(
                title = "Wi-Fi",
                icon = Icons.Outlined.Wifi,
                bytes = state.deviceTraffic.wifiBytes,
                state = state,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DeviceTrafficCard(
    title: String,
    icon: ImageVector,
    bytes: Long?,
    state: DashboardUiState,
    modifier: Modifier = Modifier,
) {
    val granted = state.device.usageAccessGranted
    val loaded = state.deviceTraffic.loaded
    GlassCard(modifier = modifier) {
        IconBadge(
            icon = icon,
            tint = if (granted && bytes != null) DspColors.Neon else DspColors.TextSecondary,
            size = 38.dp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = DspColors.TextSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            when {
                !granted -> "—"
                !loaded -> "…"
                bytes != null -> Format.bytes(bytes)
                else -> "—"
            },
            style = MaterialTheme.typography.titleLarge,
            color = if (granted && bytes != null) DspColors.TextPrimary else DspColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            when {
                !granted -> "Requires usage access"
                !loaded -> "Checking today"
                bytes != null -> "Used today"
                else -> "Unavailable on this device"
            },
            style = MaterialTheme.typography.labelSmall,
            color = DspColors.TextSecondary,
        )
    }
}

@Composable
private fun SmartDataSaverCard(
    state: DashboardUiState,
    viewModel: DashboardViewModel,
    actions: AppActions,
    onOpenApps: () -> Unit,
) {
    GlassCard(title = "Smart Data Saver") {
        GlassSwitchRow(
            label = "Smart Data Saver",
            description = if (state.device.usageAccessGranted) {
                "Blocks background traffic for controlled apps without an active rule."
            } else {
                "Requires Usage Access — stays inactive until granted."
            },
            checked = state.settings.dataSaverEnabled,
            onChange = viewModel::setDataSaver,
        )
        if (state.settings.dataSaverEnabled && !state.device.usageAccessGranted) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = DspColors.Warning,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Usage Access is required before Smart Data Saver can take effect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.Warning,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Grant usage access",
                icon = Icons.Outlined.Visibility,
                onClick = actions.requestUsageAccess,
            )
        }
        Spacer(Modifier.height(10.dp))
        val modeText = when (state.settings.selectionMode) {
            SelectionMode.ONLY_SELECTED -> "${state.selectedCount} selected app(s)"
            SelectionMode.ALL_EXCEPT -> "All apps except ${state.selectedCount}"
        }
        Text(
            "$modeText · ${state.activeRuleCount} active rule(s)",
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        GlassButton(
            text = "Manage apps",
            icon = Icons.Outlined.Apps,
            onClick = onOpenApps,
        )
    }
}

@Composable
private fun TodayAppsCard(
    state: DashboardUiState,
    onOpenApp: (String) -> Unit,
    onOpenUsage: () -> Unit,
) {
    GlassCard(title = "Top apps today") {
        if (state.todayApps.isEmpty()) {
            Text(
                "No usage recorded today. Start protection and use a controlled app.",
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
            )
        } else {
            state.todayApps.take(4).forEachIndexed { index, app ->
                if (index > 0) Spacer(Modifier.height(4.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApp(app.packageName) }
                        .padding(vertical = 7.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.packageName, app.label, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                app.label,
                                style = MaterialTheme.typography.bodyLarge,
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
                            Format.bytes(app.usedBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = DspColors.TextSecondary,
                        )
                    }
                    val quota = app.quotaBytes
                    if (quota != null && quota > 0) {
                        Spacer(Modifier.height(6.dp))
                        UsageBar(
                            progress = app.usedBytes.toFloat() / quota.toFloat(),
                            warning = app.usedBytes >= quota,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(
            text = "Usage & reports",
            icon = Icons.Outlined.QueryStats,
            onClick = onOpenUsage,
        )
    }
}

@Composable
private fun SetupCard(
    icon: ImageVector,
    title: String,
    body: String,
    buttonText: String,
    onClick: () -> Unit,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, DspColors.Warning)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodySmall, color = DspColors.TextSecondary)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(text = buttonText, onClick = onClick)
            if (secondaryText != null && onSecondary != null) {
                GlassButton(text = secondaryText, onClick = onSecondary)
            }
        }
    }
}

@Composable
private fun FeatureGrid(
    onOpenApps: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAutoSaver: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureTile(
                icon = Icons.Outlined.Apps,
                label = "App Control",
                onClick = onOpenApps,
                modifier = Modifier.weight(1f),
                subtitle = "Allow / block",
            )
            FeatureTile(
                icon = Icons.Outlined.Speed,
                label = "Speed Limiter",
                onClick = onOpenSpeed,
                modifier = Modifier.weight(1f),
                subtitle = "Global & per-app",
            )
            FeatureTile(
                icon = Icons.Outlined.DataSaverOn,
                label = "Auto Saver",
                onClick = onOpenAutoSaver,
                modifier = Modifier.weight(1f),
                subtitle = "Automation",
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureTile(
                icon = Icons.Outlined.QueryStats,
                label = "Usage & Reports",
                onClick = onOpenUsage,
                modifier = Modifier.weight(1f),
                subtitle = "Trends",
            )
            FeatureTile(
                icon = Icons.Outlined.Article,
                label = "Logs",
                onClick = onOpenLogs,
                modifier = Modifier.weight(1f),
                subtitle = "Diagnostics",
            )
            FeatureTile(
                icon = Icons.Outlined.Settings,
                label = "Settings",
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f),
                subtitle = "VPN & backup",
            )
        }
    }
}
