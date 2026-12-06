# Release Signing Guide — LOCK IN – NO BRAIN ROT

This project is configured so signing credentials are **never** hardcoded in Gradle build files or committed to version control.

## 1. How Signing Configuration Works

`app/build.gradle.kts` resolves release signing credentials in this order:
1. **Environment variables** (recommended for CI/CD and terminal builds):
   - `LOCKIN_KEYSTORE_PATH`
   - `LOCKIN_KEYSTORE_PASSWORD`
   - `LOCKIN_KEY_ALIAS`
   - `LOCKIN_KEY_PASSWORD`
2. **Untracked local `keystore.properties`** in the project root (ignored by `.gitignore`). See `keystore.properties.example`.

## 2. Preserving Your Signing Key for Future Updates

> **CRITICAL:** Android and Google Play enforce signature continuity. Once you distribute or install an APK signed with a release keystore, every future update (`versionCode` 2, 3, ...) **must** be signed with the **same** keystore and key alias (or enrolled in Play App Signing with this upload/app key).

Best practices:
- Back up your `.jks` keystore file and its passwords in an encrypted password manager or offline hardware vault.
- Never commit `*.jks`, `*.keystore`, or `keystore.properties` to Git.
- Keep `enableV1Signing = true`, `enableV2Signing = true`, and `enableV3Signing = true` enabled (already configured in `app/build.gradle.kts`) for Android 9+ and Play App Signing compatibility.

## 3. Building & Verifying a Signed Release APK

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:LOCKIN_KEYSTORE_PATH = "release-signing\lockin-release.jks"
$env:LOCKIN_KEYSTORE_PASSWORD = "<your-store-password>"
$env:LOCKIN_KEY_ALIAS = "lockin-release"
$env:LOCKIN_KEY_PASSWORD = "<your-key-password>"

.\gradlew.bat assembleRelease
```

Verify the signature with Android SDK `apksigner`:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
```
