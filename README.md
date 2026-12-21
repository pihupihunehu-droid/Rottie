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

## Milestone 0 (current)

- ✅ Rust core: easing, fade in/out, keyframe evaluation, 4 blur definitions, motion-blur velocity formula
- ✅ Lottie JSON export with `ef` ty 29 Gaussian blur + compatibility report
- ✅ JNI bridge + Compose UI with live frame/opacity preview
- ⏭️ Next: Skia preview renderer, layer panel, timeline keyframe editing, MP4/GIF exporters
