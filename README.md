# TactiCode

Tactile International Morse Code communication app for Android — vibration transmission,
touchscreen input, validation, and text-to-speech, built with Kotlin and Jetpack Compose.

- **Send (touchscreen keyer):** tap for a dot, hold for a dash, with live decoding, validation, visual signal monitoring, and Text-to-Speech.
- **Receive (text to tactile):** type text to encode it into Morse vibration pulses with adjustable speed and synchronized visual playback.
- **Learn:** tap any letter or digit in the Morse reference grid to preview its pattern.

Requires Android 7.0 (API 24) or newer. Hardware vibration depends on the device.

## Download and install the app

Every successful push to `main` builds a debug APK and publishes it to the
[`latest-apk` release](https://github.com/owenwogu-ryomen/Biosynex_Tacticode/releases/tag/latest-apk):

1. On your Android device, open the [`latest-apk` release](https://github.com/owenwogu-ryomen/Biosynex_Tacticode/releases/tag/latest-apk) and download `TactiCode-debug.apk`
   (or download the `TactiCode-APK` artifact from a workflow run).
2. Allow **Install unknown apps** for your browser/file manager when prompted, then open the APK.
3. Open **TactiCode** and enable **Tactile Haptics** in the startup prompt if you want vibration output.

The APK is signed with a committed debug key (`debug.keystore.base64`), so newer builds install **over** older CI builds as an
update — you only need to uninstall first if you switch to a build signed with a different key (for example from Android Studio or AI Studio).

## Build and test locally

Requires JDK 21 and the Android SDK (compile SDK 36.1).

```bash
# The build expects a debug keystore at the repo root.
base64 -d debug.keystore.base64 > debug.keystore

./gradlew testDebugUnitTest   # unit + Robolectric tests
./gradlew assembleDebug       # output: app/build/outputs/apk/debug/app-debug.apk
```

## CI

`.github/workflows/build-apk.yml` runs on pushes and pull requests to `main`/`master`, and can be started manually
from the **Actions** tab (`workflow_dispatch`). It provisions the debug keystore from `debug.keystore.base64`, runs
unit tests, builds the APK, verifies its signature with `apksigner`, and uploads the `TactiCode-APK` artifact.
Pushes to `main` also refresh the `latest-apk` release.

## Publishing to Google Play (production release)

The automated `latest-apk` release is a **debug-signed APK** intended for direct installation and testing.
Google Play requires an **Android App Bundle (`.aab`)** signed with a **private upload key** — never commit a production upload key or its passwords to Git.

1. Choose your permanent `applicationId` in `app/build.gradle.kts` before the first Play Console upload (currently `com.aistudio.tacticode.mrxvkp`; Play package IDs cannot be changed later).
2. Generate an upload keystore (`my-upload-key.jks`, alias `upload`, matching `signingConfigs.release`) and provide it only via GitHub Actions secrets or local environment variables:
   - `KEYSTORE_PATH` (or place `my-upload-key.jks` at the repo root locally)
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
3. Run `./gradlew bundleRelease` and upload `app/build/outputs/bundle/release/app-release.aab` to Play Console with Play App Signing enabled.
4. Bump `versionCode` and `versionName` in `app/build.gradle.kts` for each Play release.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/com/example/morse` | Morse encoding/decoding engine |
| `app/src/main/java/com/example/tactile` | Vibration/haptic transmission |
| `app/src/main/java/com/example/speech` | Text-to-speech output |
| `app/src/main/java/com/example/ui` | Compose UI, screens, and view model |
