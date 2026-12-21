#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
bash "$ROOT/scripts/build-rust-android.sh"

cd "$ROOT/android"
./gradlew assembleDebug --no-daemon

echo "APK -> android/app/build/outputs/apk/debug/app-debug.apk"
