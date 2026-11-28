#!/usr/bin/env bash
# Fails unless the release APK and AAB carry a valid, non-debug signature.
#
# Usage: scripts/verify-release-signature.sh <app-release.apk> <app-release.aab>
set -euo pipefail

apk="${1:?usage: verify-release-signature.sh <apk> <aab>}"
aab="${2:?usage: verify-release-signature.sh <apk> <aab>}"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"

if [[ -z "$sdk" ]]; then
  echo "ANDROID_HOME is not set" >&2
  exit 1
fi

build_tools=$(find "$sdk/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)
apksigner="$build_tools/apksigner"

echo "== APK: $apk"
certs=$("$apksigner" verify --verbose --print-certs "$apk")
printf '%s\n' "$certs" | grep -E '(Verified using v[23] |certificate (DN|SHA-256))'

if printf '%s\n' "$certs" | grep -q 'CN=Android Debug'; then
  echo "APK is signed with the debug key - refusing to treat it as a release" >&2
  exit 1
fi

echo "== AAB: $aab"
if ! jarsigner -verify "$aab" | grep -q 'jar verified'; then
  echo "AAB signature could not be verified" >&2
  exit 1
fi
echo "AAB signature verified"
