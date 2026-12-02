# Building

```sh
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest
```

Needs JDK 17+ and the Android SDK with platform 36 and build-tools 35.0.0.

## Versions

AGP 8.11.1, Kotlin 2.2.0, Compose BOM 2025.09.00 with `material3` pinned to 1.4.0 (the BOM alone resolves 1.3.2). `compileSdk 36`, `targetSdk 35`, `minSdk 26`.

The Material 3 Expressive APIs are internal in `material3` 1.4.0, and 1.5.0 needs AGP 9.1+ and Compose 1.12. So the expressive parts are built by hand on stable APIs:

- Spring motion: `ui/theme/Theme.kt`
- Button press jiggle: `ui/components/Jiggle.kt`
- Button shape morph: `ui/components/DriveButton.kt`
- Wavy speed ring: `ui/components/SpeedGauge.kt`
- Odometer digits: `ui/components/OdometerText.kt`

The colorways are hand-tuned in the HCT color space (`ui/theme/Palette.kt`).

## arm64 Linux

My machine is aarch64, and the `aapt2` that AGP downloads from Maven is x86-64 only. `source tools/env.sh` before building points everything at a local `toolchain/` folder (gitignored): JDK 21, Gradle 8.13, Android platforms 35 and 36, build-tools 35.0.0, and an arm64 `aapt2`.

That `aapt2` is a third-party build (Commit451/android-arm-build-tools `platform-tools-35.0.1`, SHA-256 `c57d02d2…8cf0`, checked against the release's `SHA256SUMS`). It runs through a wrapper inside a bubblewrap sandbox: read-only system, no network, and only the project and `/tmp` writable.

## Release builds

Release builds leave out the Google-encrypted dependency metadata block that the Android build adds by default. CI builds the release APK twice from clean and checks the two are identical.

### Signing

Release builds are signed from `keystore.properties` (gitignored) or the `MD_STORE_FILE`, `MD_STORE_PASSWORD`, `MD_KEY_ALIAS` and `MD_KEY_PASSWORD` environment variables. Without them the release APK is built unsigned, which is what CI does.
