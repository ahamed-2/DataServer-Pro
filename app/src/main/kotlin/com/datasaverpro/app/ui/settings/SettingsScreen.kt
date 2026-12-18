package com.datasaverpro.app.ui.settings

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.data.model.Ipv6Mode
import com.datasaverpro.app.data.model.NetworkType
import com.datasaverpro.app.data.model.SelectionMode
import com.datasaverpro.app.log.LogLevel
import com.datasaverpro.app.service.BatteryOptimizations
import com.datasaverpro.app.service.TunnelState
import com.datasaverpro.app.ui.components.ChoicePill
import com.datasaverpro.app.ui.components.GlassButton
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassSwitchRow
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.GlowButton
import com.datasaverpro.app.ui.components.GradientDivider
import com.datasaverpro.app.ui.components.IconBadge
import com.datasaverpro.app.ui.components.LabeledRow
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.components.StatusDot
import com.datasaverpro.app.ui.navigation.AppActions
import com.datasaverpro.app.ui.theme.DspColors

@Composable
fun SettingsScreen(
    actions: AppActions,
    onOpenLogs: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    val context = LocalContext.current
    val vendorHint = remember { BatteryOptimizations.vendorHint(context) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(title = "Settings", subtitle = "Protection, data policy and backups")
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    VpnPermissionsCard(
                        state = state,
                        actions = actions,
                        vendorMessage = vendorHint?.message,
                        hasVendorSettings = vendorHint?.settingsIntent != null,
                    )
                }

                item {
                    GlassCard(title = "Data Saver configuration") {
                        GlassSwitchRow(
                            label = "Data Saver mode",
                            description = "Block background traffic of controlled apps that have no active rule. Requires Usage Access.",
                            checked = s.dataSaverEnabled,
                            onChange = viewModel::setDataSaver,
                        )
                        GlassSwitchRow(
                            label = "Low Data Mode",
                            description = "Applies conservative fallback caps (at most 1 Mbps download / 512 kbps upload) to controlled apps without an active rule.",
                            checked = s.lowDataModeEnabled,
                            onChange = viewModel::setLowDataMode,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Which apps are routed through the tunnel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DspColors.TextSecondary,
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            ChoicePill(
                                label = "Selected apps only",
                                selected = s.selectionMode == SelectionMode.ONLY_SELECTED,
                                onClick = { viewModel.setSelectionMode(SelectionMode.ONLY_SELECTED) },
                            )
                            ChoicePill(
                                label = "All except selected",
                                selected = s.selectionMode == SelectionMode.ALL_EXCEPT,
                                onClick = { viewModel.setSelectionMode(SelectionMode.ALL_EXCEPT) },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        GlassSwitchRow(
                            label = "Relay IPv6",
                            description = "Off fast-rejects IPv6 instead of relaying it (lower overhead).",
                            checked = s.ipv6Mode == Ipv6Mode.RELAY,
                            onChange = {
                                viewModel.setIpv6Mode(if (it) Ipv6Mode.RELAY else Ipv6Mode.FAST_REJECT)
                            },
                        )
                        GlassSwitchRow(
                            label = "Exempt DNS from throttling",
                            description = "Keeps name resolution fast for streaming, gaming and VoIP.",
                            checked = s.exemptDns,
                            onChange = viewModel::setExemptDns,
                        )
                        GlassSwitchRow(
                            label = "Auto-start after reboot",
                            description = "Re-arms the tunnel at boot while VPN consent is still valid.",
                            checked = s.autoStartOnBoot,
                            onChange = viewModel::setAutoStart,
                        )
                        LabeledRow("Network", state.device.network.pretty())
                    }
                }

                item {
                    GlassCard(title = "Logging & diagnostics") {
                        Text(
                            "Minimum level persisted to the log viewer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DspColors.TextSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            LogLevel.entries.forEach { level ->
                                ChoicePill(
                                    label = level.name,
                                    selected = s.logLevel == level.ordinal,
                                    onClick = { viewModel.setLogLevel(level) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        GlassButton(
                            text = "Open logs",
                            icon = Icons.Outlined.Article,
                            onClick = onOpenLogs,
                        )
                    }
                }

                item {
                    GlassCard(title = "Backup & Restore") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Outlined.CloudUpload, DspColors.Neon, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Rules, quotas, selection and settings only — no usage history or logs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DspColors.TextSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "Export",
                                icon = Icons.Outlined.CloudUpload,
                                onClick = actions.exportConfig,
                            )
                            GlassButton(
                                text = "Import",
                                icon = Icons.Outlined.CloudDownload,
                                onClick = actions.importConfig,
                            )
                        }
                    }
                }

                item {
                    GlassCard(title = "About Data Saver Pro") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Outlined.Security, DspColors.Neon, size = 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "Data Saver Pro ${state.versionName}",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    if (state.netstackEngine) {
                                        "gVisor netstack engine (real forwarding)"
                                    } else {
                                        "Loopback development engine (no forwarding)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.netstackEngine) DspColors.Neon else DspColors.Warning,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Info,
                                contentDescription = null,
                                tint = DspColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Root-free, on-device. No trackers, no remote server. " +
                                    "Apache-2.0 licensed; based on the NetValve authors' work. See NOTICE.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DspColors.TextSecondary,
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun VpnPermissionsCard(
    state: SettingsUiState,
    actions: AppActions,
    vendorMessage: String?,
    hasVendorSettings: Boolean,
) {
    val running = state.tunnelRunning
    GlassCard(title = "VPN & Permissions") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = Icons.Outlined.Security,
                tint = if (running) DspColors.Neon else DspColors.TextSecondary,
                size = 40.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when (state.status.state) {
                        TunnelState.RUNNING -> "Tunnel active"
                        TunnelState.PAUSED -> "Tunnel paused"
                        TunnelState.STARTING -> "Starting tunnel…"
                        TunnelState.ERROR -> "Tunnel error"
                        TunnelState.REVOKED -> "VPN consent revoked"
                        TunnelState.STOPPED -> "Tunnel off"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                val message = state.status.message
                Text(
                    when {
                        message != null -> message
                        running -> "${state.status.controlledAppCount} app(s) controlled"
                        state.vpnConsentNeeded -> "VPN permission is requested on first start."
                        else -> "VPN permission ready"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (message != null) DspColors.Error else DspColors.TextSecondary,
                )
            }
            StatusDot(
                active = running,
                label = if (running) "ON" else "OFF",
            )
        }
        Spacer(Modifier.height(12.dp))
        if (running) {
            GlassButton(
                text = "Restart tunnel",
                icon = Icons.Outlined.Refresh,
                onClick = actions.restartTunnel,
            )
        } else {
            GlowButton(
                text = "Start protection",
                icon = Icons.Outlined.PowerSettingsNew,
                onClick = { actions.toggleVpn(true) },
            )
        }

        Spacer(Modifier.height(12.dp))
        GradientDivider()
        Spacer(Modifier.height(10.dp))

        LabeledRow(
            label = "Usage access",
            value = if (state.device.usageAccessGranted) "Granted" else "Not granted",
            valueColor = if (state.device.usageAccessGranted) DspColors.Neon else DspColors.Warning,
        )
        if (!state.device.usageAccessGranted) {
            Text(
                "To grant it manually: Settings → Apps → Special access → Usage access → Data Saver Pro → Allow.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Grant usage access",
                icon = Icons.Outlined.Visibility,
                onClick = actions.requestUsageAccess,
            )
        }

        Spacer(Modifier.height(8.dp))
        LabeledRow(
            label = "Notifications",
            value = if (state.notificationsAllowed) "Allowed" else "Blocked",
            valueColor = if (state.notificationsAllowed) DspColors.Neon else DspColors.Warning,
        )
        if (!state.notificationsAllowed) {
            Text(
                "Allow notifications so data limit alerts and tunnel status can be shown.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Enable notifications",
                icon = Icons.Outlined.NotificationsActive,
                onClick = actions.requestNotifications,
            )
        }

        Spacer(Modifier.height(8.dp))
        GlassSwitchRow(
            label = "Battery optimization exemption",
            description = if (state.ignoringBatteryOptimizations) {
                "Exempt; the tunnel survives Doze."
            } else {
                "Not exempt; aggressive Doze may stop the tunnel."
            },
            checked = state.ignoringBatteryOptimizations,
            onChange = { wanted ->
                if (wanted && !state.ignoringBatteryOptimizations) actions.requestBatteryExemption()
            },
        )
        if (!state.ignoringBatteryOptimizations) {
            if (vendorMessage != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    vendorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.TextSecondary,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(
                    text = "Fix battery settings",
                    icon = Icons.Outlined.BatterySaver,
                    onClick = actions.requestBatteryExemption,
                )
                if (hasVendorSettings) {
                    GlassButton(
                        text = "Vendor settings",
                        onClick = actions.openVendorSettings,
                    )
                }
            }
        } else if (vendorMessage != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                vendorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
            if (hasVendorSettings) {
                Spacer(Modifier.height(8.dp))
                GlassButton(
                    text = "Vendor auto-start settings",
                    icon = Icons.Outlined.BatterySaver,
                    onClick = actions.openVendorSettings,
                )
            }
        }
    }
}

private fun NetworkType.pretty(): String = when (this) {
    NetworkType.WIFI -> "Wi-Fi"
    NetworkType.MOBILE -> "Mobile data"
    NetworkType.ETHERNET -> "Ethernet"
    NetworkType.VPN -> "VPN"
    NetworkType.NONE -> "Offline"
    NetworkType.OTHER -> "Other"
}
