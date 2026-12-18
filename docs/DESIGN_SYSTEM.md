# Data Saver Pro — Design System

**Direction:** Premium Neon Green AMOLED Liquid Glass. Pure-black canvas
(`#000000`), vivid neon green (`#39FF14`) and deep green (`#00A82D`) light,
glossy translucent green-tinted glass cards with neon gradient borders,
emerald ambient glow, restrained motion, high-contrast white/green-grey text.
Gold (`#FFD166`) is reserved for warnings only; pink-red (`#FF5C7A`) for
blocked/error states. Implemented natively for Jetpack Compose.

## 1. Color tokens

Defined in `ui/theme/Theme.kt` (`DspColors`).

| Token | Value | Usage |
|---|---|---|
| `Black` | `#000000` | True AMOLED canvas (no dark gray) |
| `Surface` | `#040806` | Opaque fallback surfaces |
| `SurfaceRaised` | `#07110A` | Raised opaque surfaces |
| `Neon` | `#39FF14` | Active/protected, primary CTA, ring progress |
| `NeonBright` | `#8CFF72` | Highlight / secondary accent |
| `NeonSoft` | `#C6FFB8` | Gradient start / soft highlight |
| `DeepGreen` | `#00A82D` | Gradient end / pressed / secondary accent |
| `Warning` | `#FFD166` | Warnings only (gold) — never decorative |
| `Error` | `#FF5C7A` | Blocked / destructive |
| `TextPrimary` | `#FFFFFF` | Primary text (21:1 on black) |
| `TextSecondary` | `#B8C7BC` | Secondary text (11.7:1 on black) |
| `Outline` | `#1E3A26` | Dividers, inactive strokes |
| `GlassTop` | `#1F39FF14` | Card gradient top (12% neon) |
| `GlassMid` | `#0F00A82D` | Card gradient middle (6% deep green) |
| `GlassBottom` | `#0A00A82D` | Card gradient bottom (4% deep green) |
| `GlassBorderStart` | `#9939FF14` | 1 dp gradient border start (60% neon) |
| `GlassBorderMid` | `#4D00A82D` | 1 dp gradient border middle (30% deep green) |
| `GlassBorderEnd` | `#1AFFFFFF` | 1 dp gradient border end (10% white) |
| `GlassPressed` | `#2639FF14` | Pressed / focused glass state |
| `NeonGlow` / `EmeraldGlow` | `#4D39FF14` / `#3300A82D` | Ambient radial glow |
| `OnNeon` | `#001A05` | Text/icons on neon fills (never white on neon) |
| `Track` / `TrackDark` | `#1FFFFFFF` / `#FF122018` | Chart and slider tracks |

Backwards-compatible aliases in `DspColors` (`Mint`, `MintBright`, `MintDeep`,
`Ice`, `Gold`, `Rose`, `OnMint`, `OnIce`, `MintGlow`, `IceGlow`) map onto the
neon-green tokens above; new code uses the primary token names.

Semantic pairs are validated for ≥4.5:1 on black; never place light text on a
neon fill (use `OnNeon`).

## 2. Type scale

System sans (Android `sans-serif`), tuned weights; numbers use
`FontFeatureSetting("tnum")` where available.

| Role | Size / line / weight | Notes |
|---|---|---|
| Display (hero metric) | 42 / 46 / 700 | −0.8 sp tracking |
| Headline | 28 / 34 / 700 | −0.4 sp |
| Title | 18 / 24 / 600 | |
| Body | 15 / 22 / 400 | Never below 13 sp for body |
| Label | 12 / 16 / 500 | Uppercase only for 2–3 word labels |
| Mono | 12 / 18 | Logs only |

## 3. Shape, elevation, spacing

- Cards: 26 dp radius, 1 dp neon-green gradient border, no shadow (black canvas).
- Inline controls: 16–20 dp; pills: full radius.
- Touch targets ≥ 48×48 dp; icon buttons 44 dp visual / 48 dp hit area.
- Spacing scale: 4 / 8 / 12 / 16 / 20 / 24 / 32 dp. Screen gutter 16 dp.
- Glass layers are separated by luminance, not shadows: background → ambient
  glow → card (neon-tinted glass) → pressed/focused (stronger neon tint).

## 4. Liquid-glass treatment

1. **Ambient canvas** — static radial emerald/neon glows (top-left neon,
   bottom-right deep green) behind all content. Static (battery-friendly); no
   blur required.
2. **Glass card** — vertical neon 12% → deep green 4% gradient, 1 dp neon
   gradient border (`GlassBorderStart` → `GlassBorderMid` → `GlassBorderEnd`),
   26 dp corners, subtle top highlight.
3. **Circular gauge / status orb** — black track with neon→deep-green sweep,
   radial neon glow, concentric rings; pulse animation only on the active state
   (700–1400 ms, eased); disabled under reduced motion.
4. Never stack more than 3 translucent layers; never use blur on scrolling list
   content.

## 5. Motion

- Standard: 220 ms ease-out enter, 160 ms exit; content fades + rises 8 dp.
- Toggle/CTA: press scale 0.97 (90 ms), release spring.
- No infinite decorative animation in lists. Respect system animator scale.
- Navigation transitions: subtle fade + 12 dp horizontal slide.

## 6. Icons & imagery

- Material Symbols (outlined) only via `Icons.Outlined.*` /
  `Icons.AutoMirrored.Outlined.*`; no emoji as UI icons.
- App icons are loaded from `PackageManager` (real icons, not letters, on the
  Apps screen); letter avatars remain the fallback if loading fails.
- Launcher icon: neon gradient shield (`#C6FFB8` → `#39FF14` → `#00A82D`) with
  double downward chevrons on an emerald-glowing AMOLED background.
- Splash: same shield at 240 dp, 600 ms icon animation, black background.

## 7. Accessibility checklist (pre-delivery)

- [x] Text contrast ≥4.5:1 (body) / ≥3:1 (large); tested tokens above.
- [x] 48 dp touch targets; 8 dp spacing between adjacent targets.
- [x] Every icon-only control has a content description.
- [x] Charts expose a text alternative (total + per-app labels).
- [x] State is conveyed by text + icon, not color alone.
- [x] Edge-to-edge insets handled; no content under system bars.
- [x] Motion is decorative-only and short; no flashing.
- [x] RTL-safe: start/end padding, AutoMirrored back arrow.
- [x] Destructive actions confirm (clear history, reset stats).

## 8. Component inventory

Defined in `ui/components/Components.kt`:

- `LiquidGlassBackground` — emerald/neon ambient canvas.
- `GlassTopBar` — title + actions, blurred-glass-free scrim.
- `GlassCard` / `SectionCard` — neon-tinted glass content surfaces.
- `GlowButton` / `GlassButton` / `GlassIconButton` — primary gradient CTA and
  secondary/icon controls.
- `StatusOrb` / `CircularGauge` — protection state and usage/speed ring gauges.
- `GlassPillNav` / `ChoicePill` — bottom navigation and pill selectors.
- `GlassSwitchRow` / `neonSwitchColors` — settings-style toggle rows.
- `FeatureTile` / `IconBadge` / `StatTile` — dashboard shortcuts and metrics.
- `UsageBar` / `UsageBarChart` — data-usage visualization.
- `LabeledRow` / `StatusDot` / `EmptyState` — data display and states.
- `GlassTextField` / `GlassNumberField` / `NeonSlider` — inputs and sliders.
- `GlassAlertDialog` / `DialogAction` — confirmation dialogs.
- `GradientDivider` — neon divider.
- `AppIcon` — real app icon with letter fallback.
