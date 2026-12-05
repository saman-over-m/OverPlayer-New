# OverPlayer — Android source

Native Android music player built with Kotlin and Jetpack Compose. Minimum supported Android version: API 33 (Android 13); intended to support Android 13 and later.

The source includes local MediaStore library management, playlists, favorites and listening statistics, MediaSession playback, playback-state restoration, lyrics lookup/cache, equalizer controls, themes and the approved HTML design references.

## Build

Use the included GitHub Actions workflow (`.github/workflows/android-build.yml`) to run unit tests and assemble the debug APK. See `BUILD-ON-GITHUB-FA.md` for the Persian build instructions.

This ZIP is a source package, not a prebuilt APK. A successful full Android Gradle build and on-device test must still be confirmed by GitHub Actions and real Android devices.

## Current audit notes

See `STAGE-12-AUDIT-FIX-QA-FA.md` for the latest deep-audit fixes and verification limits. Independent in-app music fingerprint recognition is intentionally deferred; the current external recognition handoff remains unchanged.
