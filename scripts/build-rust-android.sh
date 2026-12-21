#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export ANDROID_HOME="${ANDROID_HOME:-/home/exedev/origin-build/android/sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/27.2.12479018}"

. "$HOME/.cargo/env"

cd "$ROOT/rust"
cargo ndk \
  -t arm64-v8a \
  -t armeabi-v7a \
  -o "$ROOT/android/app/src/main/jniLibs" \
  build --release -p rottie-core

echo "Rust JNI libs -> android/app/src/main/jniLibs"
