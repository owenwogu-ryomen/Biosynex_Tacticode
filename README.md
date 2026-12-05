# TactiCode

Tactile International Morse Code communication prototype for Android — vibration transmission,
touchscreen input, validation, and text-to-speech.

## Download and install the app

Every push to `main` builds a debug APK and publishes it to the **`latest-apk`** release:

1. Open the [latest-apk release](https://github.com/owenwogu-ryomen/Biosynex_Tacticode/releases/tag/latest-apk).
2. Download `app-debug.apk` to the Android device.
3. Allow "Install unknown apps" for your browser/file manager when prompted, then open the APK.

The APK is signed with a committed debug key, so newer builds install **over** older ones as an
update — you only need to uninstall if you switch to a build made by a different key.

## Build locally

```bash
# The build expects a debug keystore at the repo root.
base64 -d debug.keystore.base64 > debug.keystore
./gradlew assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

Requires JDK 17+ and the Android SDK (compileSdk 36).

## CI

`.github/workflows/build-apk.yml` runs on pushes to `main`/`master` and can be started manually
from the **Actions** tab (`workflow_dispatch`). It provisions the debug keystore from
`debug.keystore.base64`, builds the APK, uploads it as a workflow artifact, and refreshes the
`latest-apk` release.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/com/example/morse` | Morse encoding/decoding engine |
| `app/src/main/java/com/example/tactile` | Vibration/haptic transmission |
| `app/src/main/java/com/example/speech` | Text-to-speech output |
| `app/src/main/java/com/example/ui` | Compose UI, screens, and view model |
