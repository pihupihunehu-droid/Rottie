# Rottie 🦀 + 🤖

Offline native Lottie animation editor. **Rust** core (scene model, easing, effects, exporters) + **Kotlin/Compose** UI, connected through JNI.

## Architecture

```
.ldproj (Rust serde, source of truth)
   ├─ easing.rs   cubic-bezier interpolation (Lottie i/o handles)
   ├─ model.rs    Project / Layer / Animatable<T> / keyframes
   ├─ effects.rs  Gaussian / Directional / Motion / Glow blur + velocity math
   ├─ lottie.rs   Lottie JSON export + compatibility report
   └─ jni.rs      Kotlin bridge
        │
        ▼
Kotlin: Compose editor UI (timeline slider, glass cards, preview)
```

Lottie is an **export target**, not the internal format. Unsupported effects (directional / motion / glow) get a compatibility warning and will be baked to raster in a later milestone.

## Toolchain (this machine)

- Rust 1.100.1 + cargo-ndk 4.1.2
- Android SDK `/home/exedev/origin-build/android/sdk` (platform 35/36, build-tools 35, NDK 27.2.12479018)
- Gradle 8.9, AGP 8.7.3, Kotlin 1.9.24, Compose BOM 2024.09.03

## Build

```bash
# Rust host tests
. "$HOME/.cargo/env"
cargo test --manifest-path rust/Cargo.toml

# Android cross-compile + JNI libs
bash scripts/build-rust-android.sh

# Full APK
bash scripts/build-apk.sh
```

APK: `android/app/build/outputs/apk/debug/app-debug.apk`

## Design references (cloned in `.references/`, gitignored)

- `react-timeline-editor` — timeline tracks/clips, drag/resize/snap, playhead
- `theatre` — keyframe/track model, easing, curve editing, serialization
- `fabric.js` — object model, transforms, selection handles, JSON round-trip

These are read-only inspiration; no code is copied verbatim.

## Screens & glass UI

- Navigation shell: Home, Projects, Assets, Settings + immersive editor route, preview and export sheets.
- Back navigation (Android Back) dismisses overlays first, then leaves the editor.
- **Real glass**: `ui/Glass.kt` uses an Android `View` with `RenderEffect` + AGSL `RuntimeShader` (API 33+) that samples the composited backdrop and displaces UVs around a lens centre — the background actually bends, with a small chromatic rim. API 31–32 falls back to backdrop blur; below 31 the ambient gradient renders normally.
- Editor is a **fixed 5-zone layout** (no whole-screen scroll): top bar (56dp) → tool strip (48dp) → canvas (weight 1f, grid + artboard + selection handles) → inspector (104dp) → timeline (196dp).
- Bottom navigation uses `Scaffold.bottomBar` — a bare `NavigationBar` placed in a `Box` renders at the **top** instead of the bottom.
- Timeline = transport (play/pause, frame step, scrubber) + ruler + one dope-sheet row per layer (clips, bezier diamonds, hold squares, playhead).

## Micro-interactions & user expectations

Reusable primitives live in `ui/Motion.kt`:

- `pressScale()` — spring dip (`0.95×`) on pointer-down, bounce back on release; observes raw pointer events so the child's ripple/click still works. Applied to nav icons, buttons, tool/inspector chips, cards, clips and keyframe dots.
- `rememberPulse()` — gentle 900ms canvas glow pulse on the selected object.
- Route change: editor slides up over the tab shell; back slides it down.
- Tab change: direction-aware horizontal crossfade (forward slides left, backward slides right).
- Sheets: `FadeScrim` fades the backdrop, `SlideUpSheet` slides content up from the bottom edge; the last overlay is remembered so the exit animation has content to animate.
- Play/pause icon crossfades; frame-step and play toggle emit haptics.
- Keyframe dots: tap selects (spring `1.5×` + white ring), tap again deselects; clip blocks select with a green border + `1.04×` lift; haptic feedback on every selection.
- Playhead follows the frame with a spring instead of jumping pixel-by-pixel.
- Android Back dismisses the topmost layer first: overlay → editor → non-home tab → exit.

## Milestone 1 (current)

- ✅ Rust core: Theatre-style keyframes (`id`, `handles`, `connected_right`, `kind`), bezier easing, Fabric-style scalar transforms + z-order, undo/redo + scrub transactions, timeline time↔px + snapping
- ✅ Lottie JSON export with `ef` ty 29 Gaussian blur + compatibility report
- ✅ JNI bridge + Compose UI: navigation shell, glass refraction, dope-sheet timeline, preview/export sheets
- ✅ 19 Rust tests passing; debug APK builds for arm64-v8a + armeabi-v7a
- ⏭️ Next: native Skia canvas renderer, real file import/export, MP4/GIF exporters, project persistence
