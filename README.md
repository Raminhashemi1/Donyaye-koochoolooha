# Donyaye Koochoolooha — v1.3.0

A Persian/English, play-based learning app for children ages 1–6, parents, and preschool educators. The same HTML application runs in an offline Android WebView and as a Progressive Web App when hosted over HTTPS.

## Current features

- 23 navigation sections with a right-to-left Persian interface and cheerful selectable themes.
- Five age bands: 1–2, 2–3, 3–4, 4–5, and 5–6 years.
- Learning banks with 40+ distinct entries across science, mathematics, language, movement, social skills, safety, art, hygiene, independence, feelings, daily missions, opposites, games, and vocabulary.
- 40 bilingual stories and 41 age-banded poem/song entries (at least eight in each age band). The visible poem carousel now uses the full age-banded bank. Unverified English-as-phonetic text is no longer shown as Persian pronunciation. The poems still need a final human editorial review for Persian meter, rhyme, and read-aloud quality.
- A circular growth chart based on saved observations, with missing domains kept visibly missing; child-specific growth histories, period comparison, quarterly reports, and JSON backup/restore.
- Multiple child profiles in one installation, with separate ages, portraits, and growth records; one shared mother portrait beside the selected child.
- Local portrait display presets (natural, colorful, watercolor-like, fantasy-like). These are visual filters, not true AI face-faithful cartoon transformations.
- Selectable offline module-entry tones (bell, pop, xylophone, or silent).
- Bundled Persian and English neural speech voices, including Persian Mana/Parisa and English Maya, with in-app voice selection and speed settings. No separate TTS app or first-run voice download is intended.
- Persian-calendar labels for date displays; native date/month input controls may still use the device's Gregorian picker.
- Local-only child profile, portrait, and growth storage; no account or cloud sync.

## Build and verification status

The latest GitHub Actions run completed source validation, built the Android debug APK, verified the bundled ONNX voice assets, and uploaded the Donyaye-Koochoolooha-APK artifact. This confirms build and packaging, not real-device audio quality or photo-rendering quality.

Before calling this a final release, still complete:
- Physical Android tests in airplane mode after a clean install, including Persian and English voice playback, voice naturalness/pronunciation, latency, memory use, and restart behavior.
- Guardian photo consent/removal and low-storage tests; verify mother/child photo persistence and profile switching on devices.
- A face-faithful cartoon transformation only if a privacy-reviewed on-device model is selected and tested. The current CSS presets do not provide this feature.
- Final editorial review of all children's poems for consistent meter, natural rhyme, and age suitability.
- Review all date entry controls if a fully Persian-calendar date picker is required rather than Persian labels beside native Gregorian pickers.

## Build a test APK

Push to the main branch, or run Actions and select Build Donyaye Koochoolooha. Download the Donyaye-Koochoolooha-APK artifact from the completed workflow.

The output is a debug-signed APK suitable for testing and direct installation. It is not a Play Store release.

## Local build requirements

- JDK 17
- Android SDK Platform 35 and Build Tools 35.0.0
- Gradle 8.9

Run:

    gradle --no-daemon assembleDebug

Output: app/build/outputs/apk/debug/app-debug.apk.

## Production release

A store-ready release needs a private signing keystore and passwords configured as protected CI secrets. Never commit signing keys or passwords to this repository.

## Privacy

Child profiles, portraits, and growth observations are stored locally on the device. Back up growth records before clearing browser or app data. Growth records are educational observations, not a medical or developmental diagnosis.


## Alphabet learning module
- A dedicated Persian and English alphabet module is available from the main navigation.
- It includes all 26 English letters and 33 Persian teaching cards (the 32-letter Persian alphabet plus a separate آ lesson).
- Each card pairs a letter with a child-friendly example word and pictorial emoji, and has separate speech buttons for the letter and example word using the app's offline speech engine.
- CI checks verify that all cards and speech controls render. Real-device pronunciation quality still requires listening tests.
