# Android signing keys

Android only accepts an app update when the APK has the same application ID and is signed by a certificate trusted for the installed app. Keep the keystore and its passwords private, and keep an encrypted backup: losing the key prevents future in-place updates signed with it.

## Local release builds

The Android release build reads these environment variables:

- `KEYSTORE_PATH`: path to a keystore file. The CI helper also accepts a Base64-encoded keystore value when the path does not exist.
- `KEYSTORE_PASSWORD`: keystore password.
- `KEY_ALIAS`: alias of the signing key.
- `KEY_PASSWORD`: key password.

Set all four before running `gradlew :androidApp:assembleRelease`. If any value is missing, Gradle produces an unsigned release APK. Do not put passwords, private keystores, or encoded keystores in source control, Gradle files, command-line arguments, or build logs.

For PowerShell, configure them in the current terminal session before building:

```powershell
$env:KEYSTORE_PATH = 'C:\secure\android-release.jks'
$env:KEYSTORE_PASSWORD = '<keystore password>'
$env:KEY_ALIAS = '<key alias>'
$env:KEY_PASSWORD = '<key password>'
.\gradlew.bat :androidApp:assembleRelease
```

## GitHub Actions

The Android build workflow reads repository or organization Actions secrets named `KEYSTORE_PATH` (or the legacy `KEYSTORE`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`. `KEYSTORE_PATH` may be the runner path to a provisioned file or a Base64-encoded keystore; the signing action materializes and validates it before Gradle runs. Configure secrets under **Settings → Secrets and variables → Actions**. Never use a public workflow artifact or repository variable for private signing material.

## Updating an existing installation

For an in-place update, preserve both the installed app's application ID and its signing certificate. This fork's release application ID is `leo.metrolist.music`; debug builds use a different ID and are not updates for the release app. The signing certificate used by the currently installed fork has SHA-256 fingerprint:

```text
f1c8885593b6afe28102da2782cdba955c1d801629787fa3ed90b1b9f2e78d20
```

The local keystore at `%USERPROFILE%\.android\debug.keystore` matches that certificate (Android's standard debug alias is `androiddebugkey`). It is suitable for reproducing this personal installation's signing identity, but a debug keystore is not a production key and should not be published or reused for unrelated apps. Replacing it with another key will make Android reject the APK as an update; uninstalling first would remove the installed app's local data.

To inspect a built APK, use Android SDK Build Tools' `apksigner verify --print-certs <apk>` and compare the signer SHA-256 fingerprint with the value above. Also verify the APK package and version before installing it.
