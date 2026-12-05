# TactiCode

TactiCode is an Android tactile International Morse Code communication app built with Kotlin and Jetpack Compose.

- **Send (touchscreen keyer):** tap for a dot, hold for a dash, with live decoding, validation, visual signal monitoring, and Text-to-Speech.
- **Receive (text to tactile):** type text to encode it into Morse vibration pulses with adjustable speed and synchronized visual playback.
- **Learn:** tap any letter or digit in the Morse reference grid to preview its pattern.

Requires Android 7.0 (API 24) or newer. Hardware vibration depends on the device.

## Download & install the APK

Every successful push to `main` runs the **Build TactiCode APK** workflow and updates the
[`latest-apk` GitHub Release](../../releases/tag/latest-apk) with `TactiCode-debug.apk`.

1. On your Android phone, open **Releases → `latest-apk`** and download `TactiCode-debug.apk`
   (or download the `TactiCode-APK` artifact from a workflow run).
2. Open the downloaded file and allow **Install unknown apps** for your browser/file manager if Android asks.
3. Install and open **TactiCode**, then enable **Tactile Haptics** in the startup prompt if you want vibration output.

Because CI always signs with the same debug key (`debug.keystore.base64`), newer builds install as updates over older ones.
If you previously installed a build signed with a different key (for example from Android Studio or AI Studio), uninstall that copy first.

## Build & test locally

Requires JDK 21 and the Android SDK (compile SDK 36.1).

```bash
# Linux / macOS: create debug.keystore from the committed base64 if you don't have one
base64 -d debug.keystore.base64 > debug.keystore

./gradlew testDebugUnitTest   # unit + Robolectric tests
./gradlew assembleDebug       # outputs app/build/outputs/apk/debug/app-debug.apk
```

## Publishing to Google Play (production release)

The automated `latest-apk` release is a **debug-signed APK** intended for direct installation and testing.
Google Play requires an **Android App Bundle (`.aab`)** signed with a **private upload key** — never commit a production upload key or its passwords to Git.

1. Choose your permanent `applicationId` in `app/build.gradle.kts` before the first Play Console upload (currently `com.aistudio.tacticode.mrxvkp`; Play package IDs cannot be changed later).
2. Generate an upload keystore (`my-upload-key.jks`, alias `upload`, matching `signingConfigs.release`) and store it plus its passwords only in GitHub Actions secrets or local environment variables:
   - `KEYSTORE_PATH` (or place `my-upload-key.jks` at the repo root locally)
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
3. Run `./gradlew bundleRelease` (or `assembleRelease`) and upload `app/build/outputs/bundle/release/app-release.aab` to Play Console with Play App Signing enabled.
4. Bump `versionCode` and `versionName` in `app/build.gradle.kts` for each Play release.
