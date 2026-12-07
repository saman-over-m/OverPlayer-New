# OverPlayer — Stage 15 Android source

Native Android music player built with Kotlin and Jetpack Compose. Minimum supported Android version: API 33 (Android 13).

Stage 15 aligns the native Compose screens with the nine approved HTML design references while preserving the stable Stage 3 playback and library engine. The approved HTML references are kept unchanged in `design-reference/approved-html/`.

## Build

Use the GitHub Actions workflow at `.github/workflows/android-build.yml`. It runs `testDebugUnitTest` and `assembleDebug` using JDK 17, Gradle 8.9 and Android SDK 35. See `BUILD-ON-GITHUB-FA.md` for Persian instructions.

## Stage 15 change and verification status

The unapproved Home / Library / Search / Queue bottom navigation bar from Stage 14 has been removed. The hamburger drawer and persistent Mini Player remain in place. The approved HTML references are preserved, but a pixel-level Compose comparison, full Gradle build, and on-device test have not been completed in this environment. GitHub Actions and real-device validation are still required.
