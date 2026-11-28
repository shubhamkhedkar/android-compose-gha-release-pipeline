# Release runbook - Rentwise

This runbook covers the one-time setup and the repeatable release procedure for the
`release.yml` workflow. Nothing here has been executed for this repository yet.

## One-time setup

### 1. Upload key

```bash
keytool -genkeypair -keystore rentwise-upload.jks -storetype PKCS12 \
  -alias rentwise-upload -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Shubham Khedkar, O=Rentwise, C=IN"
```

- Store the keystore and both passwords in a password manager.
- Never copy it into the repository; `.gitignore` blocks `*.jks`, `*.keystore`, `*.p12` and `*.pem`,
  and `gitleaks` runs in `scripts/check-local.sh`.
- With Play App Signing this key is only the **upload** key; if it leaks, request an upload-key reset in Play Console.

### 2. GitHub environments

| Environment | Protection | Secrets |
| --- | --- | --- |
| `release-signing` | Deployment branches and tags: `v*` only | `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` |
| `play-console` | Required reviewer: repository owner; tags `v*` | `PLAY_SERVICE_ACCOUNT_JSON` |

```bash
gh secret set ANDROID_KEYSTORE_BASE64 --env release-signing < <(base64 -w0 rentwise-upload.jks)
gh secret set ANDROID_KEYSTORE_PASSWORD --env release-signing
gh secret set ANDROID_KEY_ALIAS --env release-signing --body rentwise-upload
gh secret set ANDROID_KEY_PASSWORD --env release-signing
```

### 3. Google Play (only when publishing)

1. Create the app `dev.shubhamkhedkar.rentwise` in Play Console and opt in to Play App Signing.
2. Upload the first AAB manually (the Publishing API cannot create a new app).
3. In Google Cloud, create a service account, create a JSON key, and invite it in Play Console
   *Users and permissions* with "Release to testing tracks" only (add production later if needed).
4. `gh secret set PLAY_SERVICE_ACCOUNT_JSON --env play-console < key.json`, then delete `key.json`.
5. `gh variable set PLAY_PUBLISHING_ENABLED --body true`.

## Releasing

1. Merge to `main` with a green `ci` run.
2. Tag: `git tag -s v1.2.0 -m "Rentwise 1.2.0" && git push origin v1.2.0`.
   `versionName` comes from the tag, `versionCode` from `github.run_number` (monotonic per workflow).
3. Download `rentwise-release-1.2.0`, then:

   ```bash
   sha256sum --check SHA256SUMS
   gh attestation verify app-release.aab -R shubhamkhedkar/android-compose-gha-release-pipeline
   ```

4. To push to Play: *Actions -> release -> Run workflow* on the tag, `publish_to_play: true`,
   track `internal`; approve the `play-console` deployment. The upload lands as a **draft**.
5. Promote internal -> closed -> production in Play Console after testing.

## Rollback

- Play: halt the staged rollout in Play Console and promote the previous release; uploads are never deleted.
- Code: `git revert` on `main`, tag a new patch version - version codes must always increase.
