#!/usr/bin/env bash
# Ultra Code — on-device build script (Termux/aarch64, no Android Studio)
# Requires: JDK 17, Android SDK (platforms;android-34, build-tools;34.0.0), aarch64 aapt2
set -e

ROOT="$(cd "$(dirname "$0")" && pwd)"

if [ -z "${JAVA_HOME:-}" ]; then
  export JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"
fi
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/toolchain/sdk}"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export ULTRA_KS_PASS="${ULTRA_KS_PASS:-ultracode}"

# Official SDK build-tools ship x86_64 aapt2. On aarch64 we override it with a native build.
AAPT2="${AAPT2:-$(command -v aapt2 || true)}"

echo "sdk.dir=$ANDROID_SDK_ROOT" > "$ROOT/local.properties"

GRADLE="${GRADLE:-$(command -v gradle || echo "$HOME/toolchain/gradle-8.7/bin/gradle")}"

ARGS=(--no-daemon --console=plain :app:assembleRelease)
if [ -n "$AAPT2" ]; then
  ARGS+=(-Pandroid.aapt2FromMavenOverride="$AAPT2")
fi

"$GRADLE" "${ARGS[@]}"

echo
echo "APK: $ROOT/app/build/outputs/apk/release/app-release.apk"
