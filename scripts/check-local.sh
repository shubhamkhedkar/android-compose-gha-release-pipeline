#!/usr/bin/env bash
# Runs the same gates as .github/workflows/ci.yml on a workstation, plus the
# repo hygiene linters. Requires JDK 17+ and ANDROID_HOME. The linters
# (actionlint, yamllint, ShellCheck, gitleaks) run when they are on PATH.
set -euo pipefail

cd "$(dirname "$0")/.."

run_if_present() {
  local tool="$1"
  shift
  if command -v "$tool" > /dev/null 2>&1; then
    echo "== $tool"
    "$tool" "$@"
  else
    echo "== $tool not installed, skipping"
  fi
}

run_if_present actionlint
run_if_present yamllint --strict .
run_if_present shellcheck scripts/*.sh
run_if_present gitleaks dir --no-banner --redact .

echo "== gradle quality gates"
./gradlew --no-daemon \
  ktlintCheck detekt lint \
  :core:test :app:testDebugUnitTest \
  koverXmlReport koverVerify \
  assembleDebug assembleRelease
