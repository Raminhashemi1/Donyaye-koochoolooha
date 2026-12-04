# Donyaye Koochoolooha — v1.1.0

A Persian/English, play-based learning app for children ages 1–6. The same HTML application runs as an offline Android WebView app and as a Progressive Web App when hosted over HTTPS.

## Included
- 21 learning, play, worksheet, and privacy sections
- Five age bands with age-adjusted guidance
- Stories, vocabulary, songs, science, maths, language, movement, safety, art, and opposites
- Device-provided Persian and English speech
- Growth observations, period comparisons, quarterly summaries, JSON backup and restore
- Local-only profile and growth storage; no account or cloud sync
- Native Android printing and JSON backup sharing
- PWA manifest and offline service worker

## Product roadmap and handoff

The agreed next-stage requirements (offline embedded Persian/English educator voice, 40+ distinct items per module, original metrical children's poems, and a circular growth chart) are tracked in [docs/PROJECT_ROADMAP_AND_HANDOFF.md](docs/PROJECT_ROADMAP_AND_HANDOFF.md). The offline voice design and release gates are in [docs/OFFLINE_TTS_ARCHITECTURE.md](docs/OFFLINE_TTS_ARCHITECTURE.md). These are specifications; do not assume the features are implemented until verified in code and on devices.

## Build a test APK
Push to the main branch, or run Actions and select Build Donyaye Koochoolooha APK. Download the Donyaye-Koochoolooha-APK artifact from the completed workflow.

The output is app-debug.apk, a debug-signed APK suitable for testing and direct installation. It is not a Play Store release.

## Local build requirements
- JDK 17
- Android SDK Platform 35 and Build Tools 35.0.0
- Gradle 8.9

Run the following command:

    gradle --no-daemon assembleDebug

Output: app/build/outputs/apk/debug/app-debug.apk.

## Production release
A store-ready release needs a private signing keystore and passwords configured as protected CI secrets. Never commit signing keys or passwords to this repository.

## Privacy
The child profile and growth observations are stored in the local browser/WebView storage on the device. Back up growth records before clearing browser or app data. Growth records are educational observations, not a medical or developmental diagnosis.
