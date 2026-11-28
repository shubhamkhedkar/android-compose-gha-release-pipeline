#!/usr/bin/env bash
# Restores the upload keystore from the ANDROID_KEYSTORE_BASE64 secret into a
# file that only the current user can read. Used by .github/workflows/release.yml.
#
# Usage: ANDROID_KEYSTORE_BASE64=... scripts/decode-keystore.sh <output-path>
set -euo pipefail

out="${1:?usage: decode-keystore.sh <output-path>}"

if [[ -z "${ANDROID_KEYSTORE_BASE64:-}" ]]; then
  echo "::error::ANDROID_KEYSTORE_BASE64 is empty - configure the secret in the release-signing environment" >&2
  exit 1
fi

umask 077
mkdir -p "$(dirname "$out")"
printf '%s' "$ANDROID_KEYSTORE_BASE64" | base64 --decode > "$out"

size=$(wc -c < "$out")
if [[ "$size" -lt 512 ]]; then
  echo "::error::decoded keystore is only ${size} bytes - the secret is probably truncated" >&2
  rm -f "$out"
  exit 1
fi

echo "Keystore restored to ${out} (${size} bytes, mode 600)"
