# Rottie Design System (locked)

Research once, apply everywhere. Screens are compositions of this system, not
one-off designs. Token source of truth in code: `ui/Theme.kt`.

## Research basis (Refero via design MCP, 2026-12-22)

- **Style:** LaunchDarkly dark dev-tool system
  (`18a75348-513a-49d8-94f5-e2df8c118b6b`) — Signal Violet `#7084ff`,
  Voltage Blue `#405bff`, Sohne/grotesk type, hairline-white borders on
  near-black, glow over shadow, accent used as paint not fill.
  Runner-up: Retool dark (obsidian canvas).
- **Screens:** TikTok iOS editor (Edit / Timeline & History / Media Editing —
  slider transport over a timeline) and Glorify web editor (Toolbar + Sidebar
  + Stepper + Side Sheet) confirm Rottie's zone model: top bar → tools →
  canvas → inspector dock → timeline. Track labels stay fixed while lanes
  scroll (standard dope-sheet behaviour).

## Tokens

- **Canvas:** `#080C18` near-black navy. Panels are translucent tints of
  surface `#0D1420` over the refraction backdrop (glass, intentional).
- **One accent:** Voltage Blue `#405BFF` (fills: primary buttons, slider,
  switch, selected chips) + Signal Violet `#7084FF` (secondary). Light tint
  `#8FA3FF` (`RottieAccent`) for accent text/icons on dark.
- **One grey family:** blue-grey. Secondary text `#A8B3C7` (`RottieMuted`),
  surface-variant `#16202F`, outlines `#26334A/#1B2638`. No second grey.
- **Semantic data colours only** (not brand): bezier green `#69F0AE`,
  hold-key yellow `#FFD54F`, playhead `#FF8A65`, export warning `#FFD54F`.
- **Type ramp** (system sans, weights 400/500/600): headlineLarge 28/600,
  titleLarge 20/600 (sheet titles), titleMedium 16/500 (card/section titles),
  bodyMedium 14, bodySmall 12, labelLarge 14/500 (buttons), labelMedium 12,
  labelSmall 10 (micro-labels: ruler, timeline names).
- **Radius scale:** 8 micro (dots/handles) · 12 small (compact buttons) ·
  16 medium (primary buttons) · 20 large (glass cards) · 28 sheet/glass xl.
- **Spacing:** screen padding 20, card padding 16, row gaps 8–12, section gaps 16–24.

## Primitives (one definition each)

| Primitive | Where | Rule |
|---|---|---|
| `GlassSurface` card | `ui/Glass.kt` | 20dp radius, hairline gradient border |
| `ListCardRow` | `AppShell.kt` | titleMedium + bodySmall; chevron only when it navigates; value/trailing slot for info/controls |
| `ScreenHeader` | `AppShell.kt` | headlineLarge + bodySmall subtitle, every tab |
| Primary button | Material `Button` | shapes.medium, labelLarge, theme primary |
| Cancel button | Material `OutlinedButton` | paired with primary in every sheet |
| `FilterChip` tool/tab selector | Material | pressScale + haptic on select |
| `GlassButton` (editor bar) | `MainActivity.kt` | shapes.small, labelMedium |
| Sheet | `SlideUpSheet` + `FadeScrim` | scrim tap dismisses; Cancel always present |
| Timeline lane | `TimelineLane` | fixed labels left, lanes scroll; 20dp keyframe hit area |

## Motion vocabulary

- Press: `pressScale()` spring dip 0.95× (raw pointer, ripple preserved).
- Routes: editor slides up over tab shell; tabs crossfade direction-aware.
- Sheets: scrim fade + slide-up; exit keeps last overlay alive to animate out.
- Selection: spring scale (keyframe 1.5×, clip 1.04×) + border; haptic tick.
- Playhead: spring-follows frame (no pixel jumps). Canvas object: 900ms pulse.
- Haptics: nav change, play/pause, frame step, chip/tool/panel select, Back.

## Per-screen matrix

| Screen | Navigation | Primary action | Density |
|---|---|---|---|
| Home | tab | New project | comfortable |
| Projects | tab → editor push | open project row | comfortable |
| Assets | tab | select category (check + haptic) | comfortable |
| Settings | tab | toggles (Snapping/Autosave), info values | comfortable |
| Editor | overlay route (no bottom nav) | Export (top bar, accent) | compact/pro |
| Preview / Export / New / Import | sheet/modal overlay | sheet primary button; scrim/back/Cancel exits | compact |

## UX rules locked

- One primary action visually dominant per surface; Cancel is always secondary.
- Dead controls are bugs: every tappable row responds (navigate, select, or toggle).
- Back order: sheet → editor → home tab → exit.
- Editor zones never scroll as a whole screen; only panels/lanes scroll in place.

## Pre-flight (honest leftovers)

- [x] One accent hue family (blue-violet), one grey family
- [x] Radii from the scale above; type from the ramp (major texts migrated)
- [x] No emoji/glyph chrome (preview uses a drawn gradient circle)
- [ ] Editor micro-labels still use a few explicit sizes (10–11sp) — same ramp values, migration optional
- [ ] Translucent panel hexes in the editor are glass tints over the backdrop — intentional, not brand drift
- [ ] Not yet device-verified (no emulator in build VM); verify on device/emulator next pass
