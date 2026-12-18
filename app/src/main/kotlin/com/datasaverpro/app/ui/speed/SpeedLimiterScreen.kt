package com.datasaverpro.app.ui.speed

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datasaverpro.app.BuildConfig
import com.datasaverpro.app.data.model.BandwidthLimit
import com.datasaverpro.app.data.model.BandwidthUnit
import com.datasaverpro.app.ui.components.AppIcon
import com.datasaverpro.app.ui.components.ChoicePill
import com.datasaverpro.app.ui.components.CircularGauge
import com.datasaverpro.app.ui.components.GlassButton
import com.datasaverpro.app.ui.components.GlassCard
import com.datasaverpro.app.ui.components.GlassNumberField
import com.datasaverpro.app.ui.components.GlassTopBar
import com.datasaverpro.app.ui.components.GlowButton
import com.datasaverpro.app.ui.components.GradientDivider
import com.datasaverpro.app.ui.components.IconBadge
import com.datasaverpro.app.ui.components.LiquidGlassBackground
import com.datasaverpro.app.ui.components.NeonSlider
import com.datasaverpro.app.ui.components.StatTile
import com.datasaverpro.app.ui.theme.DspColors
import com.datasaverpro.app.utils.Format
import kotlin.math.roundToInt

private data class SpeedPreset(val label: String, val limit: BandwidthLimit)

private val SPEED_PRESETS = listOf(
    SpeedPreset("Unlimited", BandwidthLimit.Unlimited),
    SpeedPreset("64 kbps", BandwidthLimit(64, BandwidthUnit.KBPS, true)),
    SpeedPreset("128 kbps", BandwidthLimit(128, BandwidthUnit.KBPS, true)),
    SpeedPreset("256 kbps", BandwidthLimit(256, BandwidthUnit.KBPS, true)),
    SpeedPreset("512 kbps", BandwidthLimit(512, BandwidthUnit.KBPS, true)),
    SpeedPreset("1 Mbps", BandwidthLimit(1, BandwidthUnit.MBPS, true)),
    SpeedPreset("2 Mbps", BandwidthLimit(2, BandwidthUnit.MBPS, true)),
    SpeedPreset("5 Mbps", BandwidthLimit(5, BandwidthUnit.MBPS, true)),
    SpeedPreset("10 Mbps", BandwidthLimit(10, BandwidthUnit.MBPS, true)),
)

private fun sliderRange(unit: BandwidthUnit): ClosedFloatingPointRange<Float> = when (unit) {
    BandwidthUnit.KBPS -> 64f..4096f
    BandwidthUnit.MBPS -> 1f..100f
    BandwidthUnit.KB_S -> 8f..512f
    BandwidthUnit.MB_S -> 1f..64f
}

private fun sameEffectiveLimit(a: BandwidthLimit, b: BandwidthLimit): Boolean =
    a.bytesPerSecondOrNull() == b.bytesPerSecondOrNull()

@Composable
fun SpeedLimiterScreen(
    onOpenApp: (String) -> Unit,
    onOpenApps: () -> Unit,
    viewModel: SpeedLimiterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val direction = state.direction
    val current = state.currentLimit

    var customValue by rememberSaveable { mutableLongStateOf(1L) }
    var customUnit by rememberSaveable { mutableStateOf(BandwidthUnit.MBPS) }

    LaunchedEffect(direction, current) {
        val rate = current.bytesPerSecondOrNull()
        if (rate != null) {
            customUnit = current.unit
            customValue = current.value.coerceAtLeast(1)
        }
    }

    Box(Modifier.fillMaxSize()) {
        LiquidGlassBackground()
        Column(Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Speed Limiter",
                subtitle = "Global and per-app bandwidth caps",
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { LimitGaugeCard(state = state) }

                if (!BuildConfig.USE_NETSTACK) {
                    item {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Outlined.Warning, DspColors.Warning, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Loopback development engine: throttling and caps are enforced by the engine, " +
                                        "but this build does not forward traffic upstream.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DspColors.Warning,
                                )
                            }
                        }
                    }
                }

                item {
                    GlobalControlCard(
                        state = state,
                        customValue = customValue,
                        customUnit = customUnit,
                        onCustomValueChange = { customValue = it.coerceAtLeast(1) },
                        onCustomUnitChange = { unit ->
                            customUnit = unit
                            val range = sliderRange(unit)
                            customValue = customValue.coerceIn(
                                range.start.toLong().coerceAtLeast(1L),
                                range.endInclusive.toLong(),
                            )
                        },
                        onDirectionChange = viewModel::setDirection,
                        onApplyPreset = { preset -> viewModel.setLimit(direction, preset.limit) },
                        onApplyCustom = {
                            viewModel.setLimit(
                                direction,
                                BandwidthLimit(customValue.coerceAtLeast(1), customUnit, true),
                            )
                        },
                    )
                }

                item {
                    PerAppLimitsCard(
                        rows = state.cappedApps,
                        onOpenApp = onOpenApp,
                        onOpenApps = onOpenApps,
                    )
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun LimitGaugeCard(state: SpeedLimiterUiState) {
    val direction = state.direction
    val current = state.currentLimit
    val capBytes = current.bytesPerSecondOrNull()
    val live = when (direction) {
        SpeedDirection.DOWNLOAD -> state.stats.liveDownloadBps
        SpeedDirection.UPLOAD -> state.stats.liveUploadBps
    }
    val progress = if (capBytes != null && capBytes > 0) {
        live.toFloat() / capBytes.toFloat()
    } else {
        0f
    }
    val warning = capBytes != null && live > capBytes

    GlassCard(title = "Current limit") {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularGauge(
                progress = progress,
                size = 220.dp,
                warning = warning,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (direction == SpeedDirection.DOWNLOAD) "DOWNLOAD LIMIT" else "UPLOAD LIMIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = DspColors.TextSecondary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        Format.bandwidthLimit(current),
                        style = MaterialTheme.typography.headlineSmall,
                        color = when {
                            capBytes == null -> DspColors.TextPrimary
                            warning -> DspColors.Warning
                            else -> DspColors.Neon
                        },
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "live ${Format.rate(live)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DspColors.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                label = "Live download",
                value = Format.rate(state.stats.liveDownloadBps),
                modifier = Modifier.weight(1f),
                accent = DspColors.Neon,
            )
            StatTile(
                label = "Live upload",
                value = Format.rate(state.stats.liveUploadBps),
                modifier = Modifier.weight(1f),
                accent = DspColors.NeonBright,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when {
                !state.tunnelActive -> "Start protection to see live throughput against the cap."
                capBytes == null -> "No global ${direction.label.lowercase()} cap for controlled apps without a rule."
                else -> "Ring shows live throughput against the ${Format.bandwidthLimit(current)} cap."
            },
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
    }
}

@Composable
private fun GlobalControlCard(
    state: SpeedLimiterUiState,
    customValue: Long,
    customUnit: BandwidthUnit,
    onCustomValueChange: (Long) -> Unit,
    onCustomUnitChange: (BandwidthUnit) -> Unit,
    onDirectionChange: (SpeedDirection) -> Unit,
    onApplyPreset: (SpeedPreset) -> Unit,
    onApplyCustom: () -> Unit,
) {
    val direction = state.direction
    val current = state.currentLimit
    val range = sliderRange(customUnit)

    GlassCard(title = "Global speed control") {
        Text(
            "Applies to controlled apps that have no active per-app rule. Changes apply live.",
            style = MaterialTheme.typography.bodySmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeedDirection.entries.forEach { dir ->
                ChoicePill(
                    label = dir.label,
                    selected = direction == dir,
                    onClick = { onDirectionChange(dir) },
                    icon = if (dir == SpeedDirection.DOWNLOAD) {
                        Icons.Outlined.Download
                    } else {
                        Icons.Outlined.Upload
                    },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SPEED_PRESETS.forEach { preset ->
                ChoicePill(
                    label = preset.label,
                    selected = sameEffectiveLimit(current, preset.limit),
                    onClick = { onApplyPreset(preset) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GradientDivider()
        Spacer(Modifier.height(12.dp))
        Text(
            "Custom limit",
            style = MaterialTheme.typography.titleSmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        GlassNumberField(
            label = "Value",
            value = customValue,
            onChange = onCustomValueChange,
            modifier = Modifier.width(148.dp),
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BandwidthUnit.entries.forEach { unit ->
                ChoicePill(
                    label = unit.label,
                    selected = customUnit == unit,
                    onClick = { onCustomUnitChange(unit) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        NeonSlider(
            value = customValue.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { value -> onCustomValueChange(value.roundToInt().toLong()) },
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "${range.start.toInt()} – ${range.endInclusive.toInt()} ${customUnit.label}",
            style = MaterialTheme.typography.labelSmall,
            color = DspColors.TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Apply $customValue ${customUnit.label} ${direction.label.lowercase()} cap",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
                modifier = Modifier.weight(1f),
            )
            GlowButton(
                text = "Apply",
                onClick = onApplyCustom,
            )
        }
        if (state.settings.lowDataModeEnabled) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Low Data Mode is enabled in Auto Saver: fallback caps are limited to at most " +
                    "1 Mbps download and 512 kbps upload.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.Warning,
            )
        }
    }
}

@Composable
private fun PerAppLimitsCard(
    rows: List<CappedAppRow>,
    onOpenApp: (String) -> Unit,
    onOpenApps: () -> Unit,
) {
    GlassCard(title = "Per-app limits") {
        if (rows.isEmpty()) {
            Text(
                "No per-app caps are configured. Open an app to set download or upload limits, quotas and schedules.",
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
            )
        } else {
            Text(
                "Active per-app caps override the global limit.",
                style = MaterialTheme.typography.bodySmall,
                color = DspColors.TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            rows.forEachIndexed { index, row ->
                if (index > 0) GradientDivider()
                val caps = buildList {
                    if (row.hasDownload) add("↓ ${Format.bandwidthLimit(row.download)}")
                    if (row.hasUpload) add("↑ ${Format.bandwidthLimit(row.upload)}")
                }.joinToString(" · ")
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
                            caps,
                            style = MaterialTheme.typography.labelSmall,
                            color = DspColors.NeonSoft,
                            maxLines = 1,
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
            text = "Manage apps",
            icon = Icons.Outlined.Apps,
            onClick = onOpenApps,
        )
    }
}
