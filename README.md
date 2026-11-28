# android-compose-gha-release-pipeline

Production-style CI/CD for a native Android app, built on **GitHub Actions** and **Gradle**.
The app, **Rentwise**, is a Kotlin + Jetpack Compose rental-quote calculator for a jewellery
rental counter: pick a piece, choose days and quantity, and it shows the rental charge,
duration discount, 18 % GST, refundable deposit and amount payable at pickup, all in exact
paise with Indian digit grouping (`₹1,23,456.78`).

The pipeline gates every change on ktlint, detekt, Android lint, JVM unit tests and a 90 %
coverage floor, builds an R8-minified release, and has a separate tag-driven release workflow
that signs the AAB/APK from GitHub secrets, verifies the signature, attests build provenance and
can hand the bundle to Google Play behind a manual, environment-protected gate.

> GitHub Actions is **disabled** on this repository and nothing has been published anywhere.
> The workflows are complete and validated locally; see [Deploy / publish it yourself](#deploy--publish-it-yourself-later).

## Architecture

```mermaid
flowchart LR
    dev[Developer push / PR] --> ci

    subgraph ci["ci.yml (push + PR to main)"]
        wv[Gradle wrapper<br/>validation] --> sa[ktlint + detekt +<br/>Android lint<br/>SARIF to code scanning]
        wv --> ut[JVM unit tests<br/>Kover 90% gate]
        sa --> asm[assembleDebug +<br/>assembleRelease R8]
        ut --> asm
        asm --> dbg[(debug APK<br/>artifact, 7 days)]
    end

    tag[git tag vX.Y.Z] --> rel

    subgraph rel["release.yml (tag or manual)"]
        direction TB
        gates[Quality gates again] --> ks[Restore keystore<br/>from secret to RUNNER_TEMP]
        ks --> sign[bundleRelease + assembleRelease<br/>signed v2/v3]
        sign --> wipe[Delete keystore]
        wipe --> verify[apksigner / jarsigner<br/>verify, reject debug key]
        verify --> att[SHA256SUMS +<br/>build provenance attestation]
        att --> art[(signed AAB, APK,<br/>mapping.txt artifact)]
    end

    art -. "manual dispatch +<br/>PLAY_PUBLISHING_ENABLED=true +<br/>play-console approval" .-> play[play-upload job<br/>draft on chosen track]
    play -.-> gp[(Google Play Console)]

    subgraph code["Gradle build"]
        core[":core<br/>pure Kotlin pricing domain"] --> app[":app<br/>Compose UI + ViewModel"]
    end
```

## What's inside

| Area | Implementation |
| --- | --- |
| App | Kotlin 2.3, Jetpack Compose (BOM 2026.11.01, Material 3), single-activity, `StateFlow` ViewModel, edge-to-edge, adaptive vector icon |
| Modules | `:core` pure JVM pricing domain (explicit API mode, no Android dependency) and `:app` Android application |
| Build | Android Gradle Plugin 9.5 (built-in Kotlin), Gradle 9.9.3 wrapper pinned by SHA-256, configuration cache + build cache, compileSdk 37.1, targetSdk 36, minSdk 26 |
| Dependency pinning | Gradle version catalog (`gradle/libs.versions.toml`), **dependency verification** with SHA-256 for all 448 resolved components (`gradle/verification-metadata.xml`), Dependabot config for Gradle and Actions ready in `docs/dependabot.example.yml` |
| Code quality | ktlint 1.8 (official style), detekt 1.23 with warnings-as-errors, Android lint on both modules with `warningsAsErrors` and SARIF output |
| Tests | 27 JVM unit tests (domain + ViewModel), Kover line-coverage gate at 90 % |
| Release | R8 minify + resource shrinking, v2/v3 signing from env-injected secrets, signature verification script, SHA256SUMS, `actions/attest-build-provenance` |
| CI hardening | Every action pinned to a full commit SHA, workflow-level `permissions` read-only (`{}` for release), per-job escalation only where needed, `persist-credentials: false`, concurrency groups, timeouts, secrets confined to GitHub environments |

### Pipeline stages

**`ci.yml`** - on push / PR to `main`:

1. `wrapper-validation` - checks `gradle-wrapper.jar` against Gradle's published checksums.
2. `static-analysis` - `ktlintCheck detekt lint`; lint SARIF is uploaded to code scanning (only this job gets `security-events: write`).
3. `unit-tests` - `:core:test :app:testDebugUnitTest koverXmlReport koverVerify`.
4. `assemble` - `assembleDebug assembleRelease` (release is unsigned in CI because no secrets are exposed to PRs); debug APK kept 7 days for QA.

**`release.yml`** - on a `vX.Y.Z` tag or manual dispatch:

1. `signed-bundle` (environment `release-signing`, permissions `contents: read`, `id-token: write`, `attestations: write`):
   quality gates -> decode keystore into `$RUNNER_TEMP` with mode 600 -> signed `bundleRelease assembleRelease`
   (configuration cache and Gradle caching off so signing values are never written to a cache) -> keystore deleted
   -> `scripts/verify-release-signature.sh` -> SHA256SUMS -> provenance attestation -> artifact upload.
2. `play-upload` (environment `play-console`, `permissions: {}`) - **present but never run**. It only executes on a
   manual dispatch with `publish_to_play: true` *and* the repository variable `PLAY_PUBLISHING_ENABLED == 'true'`,
   re-checks the SHA256SUMS, and uploads the AAB + R8 mapping as a **draft** to the selected track.

Secrets are referenced by name only - none are stored in the repo:

| Name | Where | Purpose |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | env `release-signing` | base64 of the upload keystore (`.jks` / PKCS12) |
| `ANDROID_KEYSTORE_PASSWORD` | env `release-signing` | keystore password |
| `ANDROID_KEY_ALIAS` | env `release-signing` | key alias |
| `ANDROID_KEY_PASSWORD` | env `release-signing` | key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | env `play-console` | Google Play Developer API service-account key |
| `PLAY_PUBLISHING_ENABLED` | repo **variable** | must be `true` before the Play job can run |

## Repository layout

```text
.
├── app/                         # Android application (Compose UI, ViewModel, lint config, signing wiring)
│   └── src/{main,test}/kotlin/dev/shubhamkhedkar/rentwise/
├── core/                        # Pure Kotlin pricing domain (Money, QuoteCalculator, catalogue)
│   └── src/{main,test}/kotlin/dev/shubhamkhedkar/rentwise/core/
├── config/detekt/detekt.yml     # detekt overrides (Compose-aware)
├── gradle/
│   ├── libs.versions.toml       # version catalog - every version lives here
│   ├── verification-metadata.xml# SHA-256 pins for every dependency artifact
│   └── wrapper/                 # Gradle 9.9.3 wrapper, distribution SHA-256 pinned
├── scripts/
│   ├── check-local.sh           # run all CI gates + repo linters locally
│   ├── decode-keystore.sh       # secret -> keystore file (used by release.yml)
│   └── verify-release-signature.sh
├── docs/
│   ├── release-runbook.md       # one-time signing/Play setup and release procedure
│   └── dependabot.example.yml   # copy to .github/ when Actions are enabled
└── .github/
    └── workflows/{ci,release}.yml
```

## Prerequisites

- JDK 17 or newer (CI uses Temurin 21)
- Android SDK command-line tools with `platforms;android-37.1` and `build-tools;37.0.0`
- Optional repo linters: `actionlint`, `yamllint`, `shellcheck`, `gitleaks`
- An Android 8.0+ (API 26) device or emulator to run the app

## Step-by-step setup

```bash
git clone https://github.com/shubhamkhedkar/android-compose-gha-release-pipeline.git
cd android-compose-gha-release-pipeline

# 1. Point Gradle at your SDK (local.properties is git-ignored)
export ANDROID_HOME="$HOME/Android/Sdk"
echo "sdk.dir=$ANDROID_HOME" > local.properties

# 2. Install the exact SDK packages CI uses
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-37.1" "build-tools;37.0.0"

# 3. Run every gate the pipeline runs
scripts/check-local.sh
```

## Run it locally

```bash
./gradlew :core:test :app:testDebugUnitTest   # unit tests
./gradlew ktlintCheck detekt lint             # style + static analysis (ktlintFormat to auto-fix)
./gradlew koverHtmlReport                     # coverage report in build/reports/kover/html
./gradlew assembleDebug                       # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk   # installs as dev.shubhamkhedkar.rentwise.debug
```

Test a **signed** release locally with a throwaway key kept outside the repo:

```bash
mkdir -m 700 -p /tmp/rentwise-sign && PW=$(openssl rand -hex 16)
keytool -genkeypair -keystore /tmp/rentwise-sign/upload.jks -storetype PKCS12 \
  -alias rentwise-upload -keyalg RSA -keysize 3072 -validity 365 \
  -storepass "$PW" -keypass "$PW" -dname "CN=Rentwise Local Test"

RENTWISE_KEYSTORE_PATH=/tmp/rentwise-sign/upload.jks RENTWISE_KEYSTORE_PASSWORD="$PW" \
RENTWISE_KEY_ALIAS=rentwise-upload RENTWISE_KEY_PASSWORD="$PW" \
RENTWISE_VERSION_CODE=14 RENTWISE_VERSION_NAME=1.4.0 \
  ./gradlew --no-configuration-cache bundleRelease assembleRelease

scripts/verify-release-signature.sh app/build/outputs/apk/release/app-release.apk \
  app/build/outputs/bundle/release/app-release.aab
rm -rf /tmp/rentwise-sign
```

Run the workflows themselves locally (optional) with [`act`](https://github.com/nektos/act):
`act pull_request -W .github/workflows/ci.yml`.

## Checks

### Results of the last local run (Nov 28, 2026, IST)

Run on a clean checkout with an empty Gradle home (so dependency verification was enforced on every download):

| Check | Result |
| --- | --- |
| `actionlint` 1.7.7 (with ShellCheck on `run:` blocks) | 2 workflows, 0 findings |
| `yamllint --strict` | 0 findings |
| `shellcheck scripts/*.sh` | 3 scripts, 0 findings |
| `gitleaks` 8.30.1 (`dir` and full git history) | no leaks found |
| `ktlintCheck` (ktlint 1.8.0) | 0 violations |
| `detekt` 1.23.8 | 0 issues |
| Android lint (`:app` + `:core`, warnings as errors) | No issues found |
| JVM unit tests | 27 passed, 0 failed (core 20, app 7) |
| Kover line coverage (gate 90 %) | 99.3 % lines (145/146), 93.6 % branches |
| `assembleDebug`, `assembleRelease`, `bundleRelease` (R8) | build successful, release APK ~0.98 MB |
| Signed release with a throwaway key | `apksigner`: v2 + v3 verified; `jarsigner`: AAB verified; debug-signed APK correctly rejected |
| Dependency verification (`verification-metadata.xml`) | all artifacts matched on a fresh download |

## Deploy / publish it yourself (later)

Full detail is in [docs/release-runbook.md](docs/release-runbook.md). In short:

1. **Create an upload key** (once) with `keytool` and store it in a password manager - never in git.
2. **Enable Play App Signing** when you create the app in Play Console; Google holds the app-signing key and
   your keystore becomes the upload key only.
3. **Create environments** in *Settings -> Environments*: `release-signing` (restrict to tags `v*`) and
   `play-console` (add yourself as a required reviewer).
4. **Add the secrets** from the table above to those environments
   (`base64 -w0 upload.jks` for `ANDROID_KEYSTORE_BASE64`).
5. **Enable Actions** for the repo (and copy `docs/dependabot.example.yml` to `.github/dependabot.yml`), then push a tag: `git tag v1.0.0 && git push origin v1.0.0`.
   Download the `rentwise-release-1.0.0` artifact and check `SHA256SUMS` and
   `gh attestation verify app-release.aab -R shubhamkhedkar/android-compose-gha-release-pipeline`.
6. **Play upload** (only when ready): create a service account with release-manager access in Play Console,
   add `PLAY_SERVICE_ACCOUNT_JSON`, set the repo variable `PLAY_PUBLISHING_ENABLED=true`, then run
   *release* manually with `publish_to_play: true` and track `internal`. It uploads a **draft** you promote in Play Console.
   The very first upload of a new app must be done by hand in Play Console; the API can only update existing apps.

## Limitations

- **Not run on GitHub**: Actions are disabled on this repo, so the workflows were validated with actionlint
  and by running the identical Gradle commands locally, not on hosted runners. The Play upload job and the
  provenance attestation step have never executed.
- **No instrumented / UI tests**: there is no emulator job; Compose screens are covered by lint and manual
  testing only, and are excluded from the coverage gate.
- Dependency verification pins Linux artifacts (e.g. `aapt2` for Linux). Building on macOS/Windows needs
  `./gradlew --write-verification-metadata sha256 help` once to add those platform jars.
- `detekt` 1.23.x analyses source without type resolution; type-resolved rules need detekt 2.x.
- Catalogue data and the 18 % tax rate are hard-coded sample values; a real shop would serve them from an API
  and confirm the GST treatment with an accountant.
- GitHub-hosted runner images change; the pinned SDK install step keeps platform/build-tools stable, but the JDK
  patch level follows `setup-java`.

## Cleanup

Nothing is deployed, so there is nothing to tear down. Locally:

```bash
./gradlew clean
rm -rf ~/.gradle/caches/build-cache-1           # optional: drop the local build cache
adb uninstall dev.shubhamkhedkar.rentwise.debug  # if you installed the debug app
```

If you later publish: delete the `release-signing` / `play-console` environments (removes their secrets),
revoke the Play service-account key in Google Cloud, and unpublish or archive the app in Play Console.

## Credits

Inspired by [DevOps-Project-14 "CI/CD for Android apps with GitHub Actions"](https://github.com/NotHarshhaa/DevOps-Projects/tree/master/DevOps-Project-14)
in [NotHarshhaa/DevOps-Projects](https://github.com/NotHarshhaa/DevOps-Projects). This repository is an independent
implementation - app, build, workflows and docs are original.

## License

[MIT](LICENSE)
