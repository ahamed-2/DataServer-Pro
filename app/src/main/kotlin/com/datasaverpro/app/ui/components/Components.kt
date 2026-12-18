package com.datasaverpro.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datasaverpro.app.ui.navigation.Destination
import com.datasaverpro.app.ui.theme.DspColors

/**
 * Ambient AMOLED canvas: pure black with low-opacity neon / emerald radial
 * glows. Static by design (battery-friendly and calm); content supplies motion.
 */
@Composable
fun LiquidGlassBackground(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().background(DspColors.Black)) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(DspColors.Neon.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.10f, size.height * 0.02f),
                radius = size.minDimension * 1.15f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(DspColors.DeepGreen.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(size.width * 0.95f, size.height * 0.70f),
                radius = size.minDimension * 1.25f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(DspColors.Neon.copy(alpha = 0.05f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.minDimension * 0.9f,
            ),
        )
    }
}

/**
 * Core liquid-glass surface: glossy translucent black/green gradient fill,
 * soft top highlight and a subtle neon-green gradient border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(DspColors.GlassTop, DspColors.GlassMid, DspColors.GlassBottom),
            ),
        )
        .background(
            Brush.verticalGradient(
                0f to Color(0x12FFFFFF),
                0.24f to Color(0x00FFFFFF),
                1f to Color.Transparent,
            ),
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(DspColors.GlassBorderStart, DspColors.GlassBorderMid, DspColors.GlassBorderEnd),
            ),
            shape = shape,
        )
    val interactive = if (onClick != null) base.clickable(onClick = onClick) else base
    Box(interactive) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = DspColors.TextSecondary,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.weight(1f),
                    )
                    trailing?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

/** Backwards-compatible titled surface used across screens. */
@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = GlassCard(title = title, modifier = modifier, content = content)

/** Screen header with optional back button and actions; transparent over the canvas. */
@Composable
fun GlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigationIcon != null) {
            Box(Modifier.padding(end = 8.dp)) { navigationIcon() }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = DspColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = DspColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions,
        )
    }
}

/** Primary neon-green glossy CTA. */
@Composable
fun GlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val shape = CircleShape
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(DspColors.NeonBright, DspColors.Neon, DspColors.DeepGreen),
                ),
            )
            .background(
                Brush.verticalGradient(
                    0f to Color(0x38FFFFFF),
                    0.45f to Color(0x00FFFFFF),
                    1f to Color.Transparent,
                ),
            )
            .border(1.dp, DspColors.Neon.copy(alpha = 0.65f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = DspColors.OnNeon, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = DspColors.OnNeon,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** Secondary glass button (translucent fill, neon gradient hairline border). */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val shape = CircleShape
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x1FFFFFFF), Color(0x0AFFFFFF)),
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(DspColors.GlassBorderStart, DspColors.GlassBorderEnd)),
                shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = DspColors.Neon, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = DspColors.TextPrimary,
            maxLines = 1,
        )
    }
}

/** Circular glass icon button with a 48 dp touch target. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = DspColors.TextPrimary,
    enabled: Boolean = true,
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x1F39FF14), Color(0x0A00A82D)),
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(DspColors.GlassBorderStart, DspColors.GlassBorderEnd)),
                shape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** A compact metric tile (label above, big tabular value below). */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, accent: Color? = null) {
    Column(modifier) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = DspColors.TextSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = accent ?: DspColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Full-width empty/placeholder state. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(DspColors.Neon.copy(alpha = 0.18f), DspColors.DeepGreen.copy(alpha = 0.08f)),
                    ),
                )
                .border(1.dp, DspColors.Neon.copy(alpha = 0.32f), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp), tint = DspColors.Neon)
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = DspColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** A label/value row for detail lists. */
@Composable
fun LabeledRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = DspColors.TextPrimary,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = DspColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = valueColor)
    }
}

/** Shared neon-green switch colors. */
@Composable
fun neonSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = DspColors.OnNeon,
    checkedTrackColor = DspColors.Neon,
    checkedBorderColor = DspColors.Neon,
    checkedIconColor = DspColors.OnNeon,
    uncheckedThumbColor = DspColors.TextSecondary,
    uncheckedTrackColor = DspColors.TrackDark,
    uncheckedBorderColor = DspColors.Outline,
    uncheckedIconColor = DspColors.TextSecondary,
)

/** Labelled switch row used by Settings, Auto Saver and per-app rule editors. */
@Composable
fun GlassSwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 4.dp).alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = DspColors.TextPrimary)
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = DspColors.TextSecondary,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = neonSwitchColors(),
        )
    }
}

/** Neon-green usage progress bar (warning variant shifts to gold/error). */
@Composable
fun UsageBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    warning: Boolean = false,
) {
    val target = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(targetValue = target, animationSpec = tween(450), label = "usage")
    val colors = if (warning) {
        listOf(DspColors.Warning, DspColors.Error)
    } else {
        listOf(DspColors.NeonBright, DspColors.Neon, DspColors.DeepGreen)
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(DspColors.TrackDark),
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(colors)),
        )
    }
}

/** Small glass status badge used for statuses and rules. */
@Composable
fun StatusDot(active: Boolean, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (active) DspColors.Neon.copy(alpha = 0.14f) else Color(0x0FFFFFFF))
            .border(1.dp, if (active) DspColors.Neon.copy(alpha = 0.45f) else DspColors.GlassEdge, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) DspColors.Neon else DspColors.TextSecondary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) DspColors.Neon else DspColors.TextSecondary,
        )
    }
}

/** Rounded neon icon badge. */
@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color = DspColors.Neon,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val shape = RoundedCornerShape(size * 0.35f)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = 0.20f), tint.copy(alpha = 0.06f)),
                ),
            )
            .border(1.dp, tint.copy(alpha = 0.32f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
fun GradientDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, DspColors.Neon.copy(alpha = 0.22f), Color.Transparent),
                ),
            ),
    )
}

/**
 * Five-destination liquid-glass bottom navigation. The selected item gets a
 * neon glass capsule with a subtle glow border; unselected items stay muted.
 */
@Composable
fun GlassPillNav(
    destinations: List<Destination>,
    currentRoute: String?,
    onSelect: (Destination) -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF20A140D), Color(0xE6050B07)),
                ),
            )
            .background(
                Brush.verticalGradient(
                    0f to Color(0x16FFFFFF),
                    0.35f to Color(0x00FFFFFF),
                    1f to Color.Transparent,
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(DspColors.GlassBorderStart, DspColors.GlassBorderMid, DspColors.GlassBorderEnd)),
                shape,
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        destinations.forEach { dest ->
            val selected = currentRoute == dest.route
            val itemShape = RoundedCornerShape(20.dp)
            val itemModifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(itemShape)
                .background(
                    if (selected) {
                        Brush.verticalGradient(
                            listOf(DspColors.Neon.copy(alpha = 0.24f), DspColors.DeepGreen.copy(alpha = 0.12f)),
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    },
                )
                .then(
                    if (selected) {
                        Modifier.border(1.dp, DspColors.Neon.copy(alpha = 0.42f), itemShape)
                    } else {
                        Modifier
                    },
                )
                .clickable { onSelect(dest) }
                .padding(vertical = 6.dp)
            Column(
                modifier = itemModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    dest.icon,
                    contentDescription = dest.label,
                    tint = if (selected) DspColors.Neon else DspColors.TextSecondary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    dest.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) DspColors.Neon else DspColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Tappable choice pill (filters / segmented options) with a 48 dp touch target. */
@Composable
fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = CircleShape
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(DspColors.Neon.copy(alpha = 0.26f), DspColors.DeepGreen.copy(alpha = 0.14f)),
                    )
                } else {
                    Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color(0x08FFFFFF)))
                },
            )
            .border(
                1.dp,
                if (selected) DspColors.Neon.copy(alpha = 0.70f) else DspColors.GlassEdge,
                shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) DspColors.Neon else DspColors.TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) DspColors.Neon else DspColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Protection orb: radial neon glow + concentric rings. The pulse only runs while
 * the tunnel is active, is slow (1.4 s), and is purely decorative.
 */
@Composable
fun StatusOrb(
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "orbPulse",
    )
    val scale = if (active) pulse else 1f
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val glowColor = if (active) DspColors.Neon else DspColors.TextSecondary
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.30f), Color.Transparent),
                    center = center,
                    radius = this.size.minDimension / 2f * scale,
                ),
                radius = this.size.minDimension / 2f * scale,
            )
            drawCircle(
                color = glowColor.copy(alpha = 0.50f),
                radius = this.size.minDimension * 0.34f * scale,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(
                color = glowColor.copy(alpha = 0.20f),
                radius = this.size.minDimension * 0.44f * scale,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Box(
            Modifier
                .size(size * 0.52f)
                .clip(CircleShape)
                .background(
                    if (active) {
                        Brush.linearGradient(
                            listOf(DspColors.NeonBright, DspColors.Neon, DspColors.DeepGreen),
                        )
                    } else {
                        Brush.linearGradient(listOf(Color(0xFF22362A), Color(0xFF0B140E)))
                    },
                )
                .border(
                    1.dp,
                    if (active) DspColors.Neon.copy(alpha = 0.7f) else DspColors.GlassEdge,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Shield,
                contentDescription = null,
                tint = if (active) DspColors.OnNeon else DspColors.TextSecondary,
                modifier = Modifier.size(size * 0.24f),
            )
        }
    }
}

/**
 * Large circular neon gauge used by the Home usage ring and the Speed Limiter
 * gauge. Draws a 270° arc with an ambient glow, animated progress sweep and
 * arbitrary center content.
 */
@Composable
fun CircularGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    strokeWidth: Dp = 16.dp,
    warning: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val target = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(targetValue = target, animationSpec = tween(650), label = "gauge")
    val glowColor = if (warning) DspColors.Warning else DspColors.Neon
    val arcColors = if (warning) {
        listOf(DspColors.Warning, DspColors.Error, DspColors.Warning)
    } else {
        listOf(DspColors.DeepGreen, DspColors.Neon, DspColors.NeonBright, DspColors.Neon)
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 1.05f + 2.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            // Ambient neon glow around the active arc.
            drawArc(
                color = glowColor.copy(alpha = 0.15f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 2.1f, cap = StrokeCap.Round),
            )
            // Track.
            drawArc(
                color = DspColors.TrackDark,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            // Progress sweep.
            if (animated > 0.002f) {
                drawArc(
                    brush = Brush.sweepGradient(arcColors),
                    startAngle = 135f,
                    sweepAngle = 270f * animated,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                // Bright leading tip.
                val endAngleRad = Math.toRadians((135f + 270f * animated).toDouble())
                val radius = arcSize.width / 2f
                val cx = topLeft.x + radius + (radius * kotlin.math.cos(endAngleRad)).toFloat()
                val cy = topLeft.y + radius + (radius * kotlin.math.sin(endAngleRad)).toFloat()
                drawCircle(color = DspColors.NeonSoft, radius = strokePx * 0.36f, center = Offset(cx, cy))
            }
        }
        content()
    }
}

/** Shortcut tile for the Home feature grid. */
@Composable
fun FeatureTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tint: Color = DspColors.Neon,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .heightIn(min = 106.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(DspColors.GlassTop, DspColors.GlassMid, DspColors.GlassBottom),
                ),
            )
            .background(
                Brush.verticalGradient(
                    0f to Color(0x10FFFFFF),
                    0.35f to Color(0x00FFFFFF),
                    1f to Color.Transparent,
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(tint.copy(alpha = 0.45f), DspColors.GlassBorderEnd)),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconBadge(icon, tint = tint, size = 38.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = DspColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = DspColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun glassTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = DspColors.TextPrimary,
    unfocusedTextColor = DspColors.TextPrimary,
    focusedBorderColor = DspColors.Neon.copy(alpha = 0.7f),
    unfocusedBorderColor = DspColors.Outline,
    focusedLabelColor = DspColors.Neon,
    unfocusedLabelColor = DspColors.TextSecondary,
    cursorColor = DspColors.Neon,
    focusedContainerColor = Color(0x1439FF14),
    unfocusedContainerColor = Color(0x0AFFFFFF),
)

/** Shared glass-styled text field. */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = if (placeholder != null) {
            { Text(placeholder, color = DspColors.TextSecondary) }
        } else {
            null
        },
        label = if (label != null) {
            { Text(label) }
        } else {
            null
        },
        leadingIcon = if (leadingIcon != null) {
            { Icon(leadingIcon, contentDescription = null, tint = DspColors.Neon) }
        } else {
            null
        },
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(18.dp),
        colors = glassTextFieldColors(),
    )
}

/** Digit-only glass field for quota, cap and alert thresholds. */
@Composable
fun GlassNumberField(
    label: String,
    value: Long,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassTextField(
        value = value.toString(),
        onValueChange = { text ->
            onChange(text.filter(Char::isDigit).toLongOrNull() ?: 0L)
        },
        label = label,
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

/** Neon-styled Material slider. */
@Composable
fun NeonSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(
            thumbColor = DspColors.Neon,
            activeTrackColor = DspColors.Neon,
            inactiveTrackColor = DspColors.TrackDark,
            activeTickColor = DspColors.OnNeon,
            inactiveTickColor = DspColors.Outline,
        ),
    )
}

/** Shared glass-styled confirmation dialog. */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: String,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(26.dp),
        containerColor = DspColors.SurfaceRaised,
        titleContentColor = DspColors.TextPrimary,
        textContentColor = DspColors.TextSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}

@Composable
fun DialogAction(
    text: String,
    onClick: () -> Unit,
    color: Color = DspColors.Neon,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/** One labelled value in a [UsageBarChart]. */
data class UsageBarDatum(val label: String, val value: Long, val valueLabel: String)

/**
 * Compact usage bar chart (7-day or 30-day). Text alternative is supplied by
 * callers via the surrounding card (amounts are also printed in text).
 */
@Composable
fun UsageBarChart(
    bars: List<UsageBarDatum>,
    modifier: Modifier = Modifier,
) {
    if (bars.isEmpty()) return
    val compact = bars.size > 12
    val max = bars.maxOfOrNull { it.value }?.coerceAtLeast(1L) ?: 1L
    Row(
        modifier = modifier.fillMaxWidth().height(136.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            val fraction = (bar.value.toFloat() / max).coerceIn(0f, 1f)
            val height = (96f * fraction).coerceAtLeast(2f).dp
            val isToday = bar === bars.lastOrNull()
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(if (compact) 0.80f else 0.62f)
                        .height(height)
                        .clip(RoundedCornerShape(if (compact) 3.dp else 6.dp))
                        .background(
                            if (isToday) {
                                Brush.verticalGradient(listOf(DspColors.Neon, DspColors.DeepGreen))
                            } else {
                                Brush.verticalGradient(
                                    listOf(DspColors.Neon.copy(alpha = 0.55f), DspColors.DeepGreen.copy(alpha = 0.28f)),
                                )
                            },
                        ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) DspColors.Neon else DspColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}
