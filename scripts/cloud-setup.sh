#!/usr/bin/env bash
# Installs the Android SDK pieces JavaVisual needs, for Claude Code cloud sessions (no phone attached).
# Paste into the environment's Setup script box:   bash javavisual/scripts/cloud-setup.sh
# Environment variable to set:                      ANDROID_HOME=/opt/android-sdk
#
# What the build needs (found by running `./gradlew check :app:assembleDebug` on a bare SDK):
#   platforms/android-37.0   app/build.gradle.kts: compileSdk { version = release(37) }
#   build-tools/36.0.0       the default build-tools of AGP 9.5.1 (gradle/libs.versions.toml: agp)
#   platform-tools           AGP requires it to be present
#   cmdline-tools/latest     sdkmanager itself
# If agp or compileSdk changes, update the two versions below. All downloads come from dl.google.com.
# Idempotent; safe to run again. Needs: bash, curl, unzip, a JDK on PATH.
set -euo pipefail

SDK="${ANDROID_HOME:-/opt/android-sdk}"
CMDLINE_ZIP="commandlinetools-linux-17093898_latest.zip"
CMDLINE_SHA1="004febf4fc1c08a429c3a8bb9811ce5b48c69652"
PACKAGES=("platforms/android-37.0" "build-tools/36.0.0" "platform-tools")

mkdir -p "$SDK/cmdline-tools"
SDKMANAGER="$SDK/cmdline-tools/latest/bin/sdkmanager"

if [ ! -x "$SDKMANAGER" ]; then
  tmp="$(mktemp -d)"
  trap 'rm -rf "$tmp"' EXIT
  curl -fsSL --retry 4 -o "$tmp/cmdline.zip" "https://dl.google.com/android/repository/$CMDLINE_ZIP"
  echo "$CMDLINE_SHA1  $tmp/cmdline.zip" | sha1sum -c -
  unzip -q "$tmp/cmdline.zip" -d "$tmp/x"
  rm -rf "$SDK/cmdline-tools/latest"
  mv "$tmp/x/cmdline-tools" "$SDK/cmdline-tools/latest"
fi

# `yes` closes the pipe when sdkmanager exits; that SIGPIPE is expected, so it must not trip pipefail.
{ yes || true; } | "$SDKMANAGER" --sdk_root="$SDK" "${PACKAGES[@]}"

for p in "platforms/android-37.0" "build-tools/36.0.0" "platform-tools"; do
  [ -d "$SDK/$p" ] || { echo "cloud-setup: missing $SDK/$p" >&2; exit 1; }
done
[ -f "$SDK/licenses/android-sdk-license" ] || { echo "cloud-setup: licence not accepted" >&2; exit 1; }
echo "cloud-setup: Android SDK ready at $SDK (set ANDROID_HOME=$SDK)"

# The TypeScript track checks its interpreter against real Node.js and the TypeScript compiler (scripts/ts-tools).
# Optional: without them the differential tests of :interp-ts print SKIPPED and the recorded catalog still runs.
repo="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
if command -v npm >/dev/null 2>&1 && [ -f "$repo/scripts/ts-tools/package-lock.json" ]; then
  (cd "$repo/scripts/ts-tools" && npm ci --no-audit --no-fund) || echo "cloud-setup: npm ci in scripts/ts-tools failed; the TypeScript differential tests will be skipped" >&2
fi
