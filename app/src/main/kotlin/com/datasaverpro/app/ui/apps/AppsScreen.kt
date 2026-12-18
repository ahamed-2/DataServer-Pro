package com.datasaverpro.app.ui.apps

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.ui.components.AppIcon
import com.datasaverpro.app.ui.components.ChoicePill
import com.datasaverpro.app.ui.components.EmptyState
import com.datasaverpro.app.ui.components.GlassButton
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassIconButton
import com.datasaverpro.app.ui.components.GlassSwitchRow
import com.datasaverpro.app.ui.components.GlassTextField
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.theme.DspColors
import com.datasaverpro.app.utils.Format

@Composable
fun AppsScreen(
    onOpenApp: (String) -> Unit,
    viewModel: AppSelectionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "App Control",
                subtitle = if (state.loading) {
                    "Loading installed apps…"
                } else {
                    "${state.routedCount} of ${state.totalCount} apps routed through the tunnel"
                },
            )

            GlassTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = "Search apps",
                leadingIcon = Icons.Outlined.Search,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppFilter.entries.forEach { filter ->
                    ChoicePill(
                        label = filter.label,
                        selected = state.filter == filter,
                        onClick = { viewModel.setFilter(filter) },
                    )
                }
                ChoicePill(
                    label = "System apps",
                    selected = state.includeSystem,
                    onClick = { viewModel.setIncludeSystem(!state.includeSystem) },
                )
            }

            if (state.pendingRestart) {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Tunnel selection changed — restart the tunnel to apply.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DspColors.Warning,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        GlassButton(
                            text = "Apply",
                            icon = Icons.Outlined.Refresh,
                            onClick = viewModel::applyChanges,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DspColors.Neon)
                }
                state.apps.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.Search,
                    title = "No apps match",
                    subtitle = "Try a different search or filter.",
                    modifier = Modifier.fillMaxSize(),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            "Tunnel routes the app through Data Saver Pro. Internet access blocks it with a per-app rule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DspColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                    items(state.apps, key = { it.app.packageName }) { row ->
                        AppControlCard(
                            row = row,
                            onRoutedChange = { viewModel.setRouted(row.app.packageName, it) },
                            onAllowedChange = { allowed ->
                                viewModel.setBlocked(row.app.packageName, !allowed)
                            },
                            onOpen = { onOpenApp(row.app.packageName) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppControlCard(
    row: AppRowUi,
    onRoutedChange: (Boolean) -> Unit,
    onAllowedChange: (Boolean) -> Unit,
    onOpen: () -> Unit,
) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(row.app.packageName, row.app.label, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    row.app.label,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (row.app.isSystem) "${row.app.packageName} · system" else row.app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = DspColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "↓ ${Format.bytes(row.downloadBytes)} · ↑ ${Format.bytes(row.uploadBytes)} today",
                    style = MaterialTheme.typography.labelSmall,
                    color = DspColors.NeonSoft,
                    maxLines = 1,
                )
            }
            GlassIconButton(
                icon = Icons.Outlined.Tune,
                contentDescription = "Configure ${row.app.label}",
                onClick = onOpen,
            )
        }
        Spacer(Modifier.height(6.dp))
        GlassSwitchRow(
            label = "Tunnel",
            description = if (row.routed) "Routed through Data Saver Pro" else "Bypasses the tunnel",
            checked = row.routed,
            onChange = onRoutedChange,
        )
        GlassSwitchRow(
            label = "Internet access",
            description = if (row.blocked) {
                "Blocked — new connections are rejected"
            } else {
                "Allowed — not blocked by a rule"
            },
            checked = !row.blocked,
            onChange = onAllowedChange,
        )
    }
}
