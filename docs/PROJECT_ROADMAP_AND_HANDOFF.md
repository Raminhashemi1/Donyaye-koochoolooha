# Donyaye Koochoolooha — Product Roadmap and Handoff

Status date: 2026-12-04

This document records the agreed product changes. It is a specification and implementation checklist; items marked planned are not yet implemented or device-tested.

## Confirmed product decisions
- Target users: children ages 1–6, parents, and preschool educators.
- Every learning module must contain at least 40 genuinely distinct items. Modules may contain more where useful.
- Support five age bands: 1–2, 2–3, 3–4, 4–5, and 5–6 years.
- The intended narrator is a warm, natural female voice resembling a kind preschool teacher.
- Persian and English speech must work fully offline after installation, without requiring families to install a separate app or download voice data on first launch.
- The app should remain usable offline and keep child profile and growth data on-device.

## Additional interaction requirements (agreed 2026-12-04)
- Add child-selectable, pleasant module-entry sounds: gentle bell, cheerful bubble/pop, and xylophone tones, plus a silent option.
- Generate the short UI tones locally with Web Audio so they work offline without extra sound downloads; save the family's selection on-device.
- Selecting any module should open its content immediately in an in-place modal/overlay with a clear home/back control, rather than requiring users to scroll down to a lower content area.

## Workstreams and acceptance criteria

### A. Built-in offline speech
- Embed an on-device TTS runtime and both language models in the app package (or app-store-managed split package).
- Detect Persian and English per utterance and route to the correct bundled model.
- Do not rely on Android system TTS, AvaCore, Google TTS, Samsung TTS, or any separately installed voice app for the promised offline experience.
- Use a genuinely female Persian voice and a compatible warm educator-style English voice. Do not misrepresent speaker gender or create an unnatural voice by simply pitch-shifting a male model.
- Confirm redistribution and commercial-use licenses for runtime, model, voice recordings, and phonemizer assets.
- Adjust speech rate, pauses, and expressive phrasing for each age band.
- Add an in-app voice test and truthful statuses for model readiness and synthesis failures.
- Remove or repurpose current external voice-check/install controls once embedded TTS is functional.
- Release gate: clean install, airplane mode enabled, Persian and English tested on physical Android devices; verify APK includes model assets and supported native ABIs.

### B. Learning content
- Minimum 40 distinct items in every learning module; more than 40 is encouraged where pedagogically valuable.
- Avoid duplicate or superficially reworded items.
- Every item should include meaningful content and an age-appropriate activity; add worksheets or caregiver/teacher guidance where relevant.
- Validate item counts automatically in CI and fail the build when a module falls below 40.
- Preserve age-specific complexity, safety guidance, and inclusive non-pressuring activities.

### C. Poems, songs, and stories
- Provide at least 40 original poems/songs in the relevant module, with more where valuable.
- Poems must be genuine children's poetry: consistent meter, natural rhyme, speakable rhythm, child-friendly imagery, and a coherent idea.
- Read poems aloud during editorial review; reject prose formatted as verse or lines with forced/inaccurate rhymes.
- Published children's poetry collections may be consulted for research and inspiration, but do not reproduce copyrighted poems without permission. Cite sources for any licensed/public-domain material used.
- Align narration tempo and pauses with the poem's rhythm and age band.

### D. Child growth visualization
- Add a circular/radial chart to the growth report, covering the existing growth domains.
- Derive chart values only from saved observations and clearly state the selected period and calculation.
- Missing observations must remain missing (not zero and not an implied developmental deficit).
- Keep comparisons within the child's own observation history; do not rank children or present the chart as a diagnosis or clinical screening.
- Retain existing record export/import and privacy behavior.

### E. Quality and release
- Add automated checks for module item counts, poem structure/editorial metadata, navigation, and growth chart data handling.
- Test all modules across all five age bands.
- Test speech with network disabled and on physical devices.
- Verify app size, startup time, memory use, latency, audio quality, and Android API 23+ compatibility.
- Do not describe a feature as complete until code, CI build, and relevant device tests confirm it.

## Current repository state (verified during handoff)
- Existing app is a Persian/English HTML application hosted in Android WebView and has 21 navigation sections.
- Existing Android speech bridge uses AvaCore for Persian and the device default Android TTS engine for English. This is not the agreed embedded, fully offline architecture.
- Existing README describes device-provided speech and 21 sections.
- The offline TTS architecture and 40-item minimum are documented in docs/OFFLINE_TTS_ARCHITECTURE.md.
- The new requirements in this document are specifications; the embedded neural TTS models/runtime, 40-item expansion, original metrical poem collection, and radial chart have not yet been implemented or verified.
- Do not distribute earlier APK builds as if they satisfy this new specification.

## Suggested implementation sequence
1. Source or commission properly licensed female Persian and English voice models; verify model quality and licenses before integration.
2. Select and integrate an embedded offline runtime, bundle both models, and implement native speech routing.
3. Implement CI content inventory checks and expand every module to 40+ distinct items.
4. Commission/write and editorially scan original metrical children's poems and songs.
5. Implement the radial growth chart with missing-data-safe calculations.
6. Run CI, build APK, and complete airplane-mode device tests before sharing a release.

## Continuation prompt
Continue work on the GitHub repository Raminhashemi1/Donyaye-koochoolooha using this roadmap and docs/OFFLINE_TTS_ARCHITECTURE.md as the source of truth. First inspect the current main branch and latest workflow. Implement the agreed requirements incrementally; do not claim features are complete without code and test evidence. Prioritize a genuinely female, warm Persian/English offline narrator bundled in the APK with no separate app or first-run download, then 40+ distinct items per module, original metrical children's poems, and a missing-data-safe circular growth chart. Keep child data local, preserve existing features, and provide a tested APK only after CI and physical-device airplane-mode verification.

## Verified content inventory and release gate (2026-12-04)
A source inspection of `app/src/main/assets/index.html` found the following current counts in the seven detailed learning modules:
- Science: 10
- Mathematics: 10
- Language: 10
- Movement: 10
- Social skills: 10
- Safety: 10
- Art and creativity: 10

The current story collection contains 5 entries. The current age-banded song/poem data contains 5 entries in total (one per age band). These counts are below the agreed minimum of 40. They must be expanded with genuinely distinct, age-appropriate content; do not inflate counts with copies or trivial paraphrases.

A CI release gate has now been added in `.github/scripts/validate-app.mjs`: it blocks APK validation while any of the seven detailed modules has fewer than 40 items, or while stories and songs/poems have fewer than 40 entries each. This intentionally prevents presenting a build as meeting the agreed content requirements before the inventory is complete.

The female Persian/English offline neural voice has not been integrated. Existing UI-generated module tones are not a substitute for a natural narrator. A licensed voice/model source, bundled runtime and model assets, and airplane-mode device testing remain required before the offline voice requirement can be marked complete.

## Development update (2026-12-04): expanded content and offline speech integration
- The seven detailed learning modules now each have 40 structured items (10 original + 30 new bilingual items): science, math, language, movement, social skills, safety, and art.
- The bilingual story list now has 40 entries (5 original + 35 additional stories).
- The age-banded song/poem bank now has 40 entries (5 original + 35 additional rhyming pieces, seven per age band).
- The CI validation gate passed after the story renderers were corrected; the current content inventory satisfies the numeric minimums. Editorial review by an early-childhood educator and a Persian poetry reviewer is still desirable before calling the content professionally approved.
- A bundled offline speech engine integration is in progress using TinyAva v2. It offers Persian female voices Parisa and Mana (Mana described by its model card as a real studio human voice) and English female voice Maya. The unified model is approximately 34.4 MB, with separate Persian G2P assets and English lexicon. Model weights are CC BY 4.0 and code Apache-2.0; attribution is included in `app/src/main/assets/VOICE_MODEL_CREDITS.txt`.
- Android app build configuration now includes ONNX Runtime, Kotlin support, a build-time model asset download task, an in-app Android TTS service, and a voice selector in the settings drawer. The app is designed to bundle all voice assets so speech synthesis does not require network access or installation of another app after installation.
- Important release gate: this is not yet a verified voice release. Wait for the Android build to complete, then verify the app on a physical Android device in airplane mode, test Persian and English, compare Mana and Parisa, test first-run model loading and memory use, and confirm the voice is natural and age-appropriate. Do not mark the requirement complete based on source integration alone.

## Build verification update (2026-12-04)
- GitHub Actions completed a successful Android debug build at commit `b35901bb374b9a4b15bc8dacd54c296e933ff58a`.
- The APK verification step explicitly confirmed that `tiny-ava-v2.onnx`, both Persian G2P ONNX files, and the English phoneme lexicon are present inside the APK. Artifact size is approximately 71.5 MB.
- The app manifest has no INTERNET permission; model files are downloaded only during the build and are bundled for offline runtime.
- The offline engine is now registered as an in-app Android TTS service. Persian voice selection defaults to Mana, with Parisa as an alternative; English uses Maya. The settings drawer has buttons to preview both languages.
- Persian calendar labels now cover growth observation dates, assessment months, history dates, comparison ranges, and quarterly report ranges. Internal date storage remains ISO/Gregorian for reliable sorting; the UI presents the corresponding Persian calendar labels.
- Remaining acceptance test: install this candidate on a real Android phone, enable airplane mode, test first-run speech model loading, play the Persian Mana/Parisa and English Maya previews, and listen for naturalness, pronunciation, lag, and memory stability. A successful CI build proves packaging/compilation, not acoustic quality on every phone.


### F. Independent life skills module
- Dedicated Persian/English module “من خودم می‌تونم” with at least 40 distinct everyday skills and practical activities.
- Age-banded progression for ages 1–2, 2–3, 3–4, 4–5, and 5–6; encourage participation without pressure.
- Clearly distinguish independent practice from tasks requiring an adult nearby or adult checking. Never imply young children should be left unsupervised.
- No independent use of hot appliances, sharp tools, medicines, cleaning chemicals, electrical outlets, streets, or bathing water.
- Include navigation, printable worksheets, and the CI 40-distinct-item release gate.

### G. Family profiles and paired mother/child portraits
- One installation supports multiple child profiles. Each profile stores its own display name, language name, age band, optional portrait, and active profile selection.
- The home screen displays the mother's portrait beside the currently selected child's portrait. The mother's portrait is shared across sibling profiles; each child's portrait belongs only to that child.
- Photos are resized/compressed locally before storage. They are not uploaded or sent to a remote service. Local browser/app storage limits apply; backup/export behavior for these photos must be explicitly tested before release.
- Child growth observations are keyed to the selected profile. Legacy single-child growth data is retained through a legacy growth key when migrating the old profile.
- Photo appearance presets (natural, colorful, watercolor-like, fantasy glow) are visual filters only in this version. They are not true AI cartoon transformations. A face-faithful cartoon conversion requires a separately reviewed on-device model, parental consent, and privacy/performance testing; do not imply this is implemented until verified.
- Release tests: create at least three sibling profiles with different age bands; switch between them; confirm each profile's age, name, portrait, and growth records remain isolated; confirm the shared mother portrait remains visible; test app restart and storage-full behavior.

## Family profiles and paired portraits (2026-12-04)
- Implemented in `app/src/main/assets/index.html`: a local family profile list supports multiple children in one app installation, each with a separate age band and child portrait.
- The family home panel displays the shared mother portrait beside the currently selected child's portrait. Switching children changes the child portrait and age-specific app profile while keeping the mother portrait shared.
- Mother and child images are resized in-browser before being saved locally. No image upload endpoint or remote photo storage is used.
- Added photo display presets (natural, colorful/cartoon-like, soft watercolor-like, and fantasy-like). These are CSS presentation filters only; they are not a generative AI cartoon conversion and must not be described as one.
- Existing single-child profiles are migrated into the family profile list; legacy growth history remains associated with the migrated child. New children receive distinct profile IDs so their growth records do not collide even if names match.
- Added child-profile switching, add-child and remove-child controls. Mother photo is shared across sibling profiles; each child's photo and growth history remain separate.
- Current verification: inline JavaScript syntax check passed. The first GitHub Actions validation attempts failed at the app-assets/navigation validation step; a follow-up compatibility fix was committed. Recheck the latest workflow and exercise photo selection, profile switching, backup import/export, and growth history before calling this device-verified.
- Privacy/release follow-up: document guardian consent for storing children's images, provide a clear photo removal action, and test storage quota behavior on low-end Android devices. True AI image stylization requires a separately reviewed on-device model or explicitly consented image-processing service.
- Follow-up source/CI check: the family-profile smoke test now exercises the intended add-child flow and child-ID-scoped growth records. Inline JavaScript parses, three-child profile switching and age restoration work in the mock browser, the growth chart renders saved/missing observations, and all 22 tabs render across five age bands. The repository CI still fails a separate existing content release gate: `expanded.stories` currently contains 20 entries while the validator requires 40. The 40-entry song bank and 40+ learning-module inventory pass the local source-level count check. Do not attribute the remaining CI failure to the family portrait feature.


## Latest source audit — 2026-12-04

This audit supersedes earlier interim notes in this file that mention a 20-story bank or failed pre-expansion CI runs.

### Verified in source and CI
- The app has 22 navigation sections, Persian RTL layout, selectable cheerful themes, and five age bands.
- CI validates 40+ distinct entries in science, mathematics, language, movement, social skills, safety, art, hygiene, and independent life skills.
- Feelings and daily missions expose their full 40-item banks. The module overlay previously bypassed the full mission list; routing has been corrected. The feelings tab now opens the full 40-card bank instead of a shorter 22-item preview.
- The teacher bank contains eight plans for each of the five age bands (40 total).
- The story bank contains 40 distinct stories; the song/poem bank contains 40 entries; vocabulary and game challenge banks pass their configured gates.
- The radial growth chart uses saved observations and keeps missing domains missing. Child-specific growth storage and the three-child profile-switch smoke test pass.
- Module-entry sounds are generated locally (bell, pop, xylophone, or silent), and module content opens in an in-place overlay with a return control.
- Persian-calendar labels are used for date displays, but native date/month input controls may still show the device Gregorian picker.
- Mother and child portraits are stored locally and shown as a pair. Current appearance presets are CSS filters, not true AI face-preserving transformations.

### Latest build evidence
- GitHub Actions run 47292250153 completed successfully: source validation, Android debug APK build, ONNX speech-asset verification, and artifact upload all passed.
- The uploaded test artifact is approximately 56.3 MB. This proves compilation and packaging, not physical-device audio quality or photo behavior.

### Remaining release gates
- Physical Android clean-install and airplane-mode tests for Persian and English speech, including naturalness, pronunciation, latency, memory use, and restart behavior.
- Guardian consent/removal, photo persistence, low-storage, and profile-switch tests on real devices.
- A true face-faithful cartoon transformation requires a privacy-reviewed on-device model; current CSS presets do not satisfy that requirement.
- Final human review of Persian children's poems for meter, natural rhyme, and spoken rhythm.
- Fully Persian-calendar date-entry controls if native Gregorian date/month pickers are not acceptable.

Do not distribute the current CI artifact as a final release until these remaining gates are completed. It is an internal build candidate only.


## Alphabet learning module — 2026-12-04
- Added a dedicated main-navigation module for Persian and English letter learning.
- Persian bank: 32 alphabet letters plus a separate instructional card for آ (33 cards total); English bank: all 26 letters.
- Every card shows a letter, pronunciation guide, example word, and pictorial emoji; separate buttons speak the letter and example using the existing app speech bridge (`fa-IR` / `en-US`).
- The CI validator now checks the new navigation tab, all 33 Persian teaching cards, all 26 English cards, picture examples, and speech controls.
- The module is age-independent at the moment; future improvement could introduce age-specific letter order and phonics exercises. Real-device speech/listening tests remain required.


## Follow-up implementation — 2026-12-04

### Rendered poem-bank correction
- A source-level audit compared the poem data used by the CI count with the data actually displayed by the poem carousel.
- The CI source bank contained 41 entries (8, 8, 8, 8, 9 across the five age bands), but the visible carousel used a separate 12-item hard-coded list. This meant the earlier 40-item count did not prove the user-facing module contained 40 poems.
- Corrected the carousel to render directly from the five age-banded source banks. It now exposes all 41 entries rather than a separate 12-item subset.
- The 36 additional entries had their English lyric lines incorrectly repeated in the field labelled as approximate Persian pronunciation. Those unverified phonetic labels are now omitted; verified Persian-script phonetic guides remain available for the five original entries.
- CI now checks the source bank and rendered bank independently, requires at least eight entries in each of the five age bands, checks parallel Persian/English line structure, rejects invalid pronunciation labels, and smoke-tests the first and last rendered poem.
- Updated speech diagnostics to identify TinyAva rather than the obsolete AvaCore name, and updated the playback status to identify the bundled offline narrator.

### Current verification boundary
- These are source-level corrections and automated release gates. They do not replace human review of meter/rhyme or physical Android listening tests.
- The latest candidate remains a debug APK until the updated CI build passes and the physical-device airplane-mode checks are completed.


### Age-aware offline speech update — 2026-12-04
- The active child age band is now passed from the WebView speech bridge into the native TinyAva application state.
- The five age bands use distinct sentence pauses (420, 340, 270, 210, and 160 ms) and small pitch-range adjustments, alongside the existing age-specific speech-rate scaling.
- The speech engine inserts silence between synthesized sentences and applies the age-adjusted pitch range without changing the saved parent voice preferences.
- CI now checks that age-band routing, pause insertion, and pitch-range adjustment remain wired into the native service.
- This is a source/build-level implementation. Listening tests on real Android hardware are still needed to judge whether each age profile sounds natural and appropriately paced.


### Offline-only release hardening — 2026-12-04
- Removed the unused Android action that opened the system screen for installing external TTS voice data. The bundled TinyAva service is the app's Android TTS engine.
- Updated speech diagnostics to use the TinyAva name consistently and removed stale UI instructions that told families to install external speech data.
- Added CI checks that fail if the Android manifest requests the INTERNET permission or if the Android bridge reintroduces the external TTS data-install action.
- This verifies the Android package's permission declaration and integration source. It does not substitute for airplane-mode testing on a physical phone.


## Cross-device Android compatibility policy (agreed 2026-12-04)
The Galaxy S23 FE (SM-S711B/DS, Android 16, One UI 8.5) is a reference test device only. It is not the product's exclusive target and must never receive a device-specific fork of the app. All fixes belong in the shared mainline application.

### Supported-device strategy
- Build one adaptive Android application for the declared Android API range and supported ABIs; do not hard-code Samsung, Xiaomi, or any single vendor behavior.
- Keep the current declared minimum at API 23 only while every dependency, native library, WebView path, and runtime feature is verified to support it. If a dependency raises the true minimum, update the declared minimum and user-facing compatibility statement rather than silently failing on older devices.
- Maintain explicit native ABI coverage. Current app configuration declares arm64-v8a and armeabi-v7a; validate that ONNX Runtime and all packaged native dependencies exist for each ABI before claiming support. Do not claim x86/x86_64 unless built and tested.
- Prefer Android App Bundle (AAB) for store distribution so Play can deliver ABI/density-appropriate splits; retain a universal/debug APK for direct QA and sideload testing.
- Keep device-specific workarounds behind capability/API checks and document the affected API/vendor. Never reduce functionality or change voice/content behavior solely for the reference handset.
- Avoid eager neural model/session initialization during Activity cold start. Load large ONNX sessions only on explicit speech demand or in the dedicated TTS service, off the UI thread, with guarded failure reporting and bounded CPU/RAM use.
- Handle missing WebView providers, unsupported ABI, low storage, memory pressure, audio focus, interrupted synthesis, and unavailable language/model assets gracefully. A speech initialization failure must not terminate the learning app.

### Required compatibility test matrix before public release
1. Reference Samsung Galaxy S23 FE on Android 16 / One UI 8.5.
2. At least one Android 8/9 low-memory device or representative emulator (API 26/28), if the declared API 23 floor is retained also test API 23/24 explicitly.
3. A mid-range Android 11–13 device from a non-Samsung vendor (for example Xiaomi/Redmi or Motorola).
4. A recent Android 14–16 device from a non-Samsung vendor.
5. Both declared ABIs (arm64-v8a and armeabi-v7a) on physical devices or ABI-matched emulators, where native runtime support is verified.
6. Small/large screens and at least one tablet layout.

For every matrix entry, run install, cold start, relaunch, navigation across all modules, profile persistence, backup/restore, audio interruption/recovery, Persian and English speech, airplane-mode speech, and upgrade-over-previous-version checks. Record device model, Android/API level, ABI, WebView version, result, crash trace, startup time, peak memory, and synthesis latency.

### Release gates
- CI: lint/static validation, content gates, unit/instrumentation tests where available, build universal APK and AAB, inspect manifest/ABIs/native libraries/model assets, and archive test reports.
- Device QA: complete the matrix above. CI success alone is not evidence of physical-device compatibility or natural speech quality.
- Staged rollout: distribute first to a small opt-in tester group, monitor crash-free starts and Android vitals, then widen rollout. Keep a rollback-capable version and migration-safe local data.
- Never describe the app as compatible with all Android phones. Publish the exact tested API/device/ABI matrix and known limitations.

### Crash investigation — S23 FE reference device
- User-reported symptom: launcher icon appears; tapping it briefly opens the app then returns to launcher.
- Confirmed device: Samsung Galaxy S23 FE, model SM-S711B/DS, Android 16, One UI 8.5.
- A cold-start risk was found in the Android bridge: two separate TextToSpeech instances were created during Activity startup even though both languages are handled by the bundled TinyAva service. MainActivity was changed to defer binding until first explicit speech request and use one bilingual TextToSpeech client.
- This is a risk-reduction change, not a confirmed root-cause fix. A physical-device crash trace (Samsung Members error report or adb logcat crash buffer) is still required to identify the actual exception.
- The CI workflow for this change must pass before distributing the candidate. After install, verify cold start before testing speech; then test both languages and airplane mode.


### S23 FE cold-start mitigation build verification (2026-12-04)
- Commit `9109cd3364f255b2635d98599554042363923a8c` defers the Android TextToSpeech client binding until the first explicit speech request and removes the duplicate Persian/English client instances.
- Commit `22f8619f26c0592122c7bbffcd56ef7e2a82fd68` adds CI source guards to prevent reintroducing eager/dual TTS client initialization.
- GitHub Actions run 47311099901 completed successfully: asset/navigation validation, Android debug APK build, bundled offline voice asset verification, and artifact upload all passed. Artifact: `Donyaye-Koochoolooha-APK`, 56,304,644 bytes.
- GitHub Actions run 47311131145 completed successfully with the same checks after the CI guard was added. Artifact: `Donyaye-Koochoolooha-APK`, 56,304,646 bytes.
- These CI runs verify compilation and packaged voice assets only. They do not prove that the user's launcher crash is fixed, nor establish compatibility across Android devices. Physical S23 FE launch testing and crash trace remain outstanding.


### UX/content corrections requested — 2026-12-04
- Fixed Android WebView file selection: the previous native chooser forced `application/json` for every HTML file input. It now honors WebView `accept` MIME types, allowing image/* selections for mother/child portraits as well as JSON backup files.
- Repositioned Settings from a vertical floating edge tab to a horizontal control beside the app title.
- Reworked Persian and English alphabet learning to show one letter per screen with previous/next navigation. Example count is age-adjusted (one example for ages 1–2, two for 2–3, three for older groups).
- Story carousel now partitions the story bank into five non-overlapping age pools using stable round-robin assignment (source index modulo five); the visible story is expanded with age-specific narrative depth and discussion/participation expectations. This is a deterministic content partition, not a substitute for expert developmental review.
- Deferred TinyAva ONNX model/session loading until the first actual synthesis request instead of loading models when Android merely binds the TTS service. Added explicit synthesis failure logging to aid diagnosis. This is an offline speech reliability improvement; voice quality and successful playback still require physical-device listening tests.
- CI release validation now checks image/document MIME handling, alphabet pagination, age-specific story partitioning, and lazy speech loading.
- Famous children's songs: do not copy full lyrics from copyrighted commercial books/recordings without a license or permission. Use original commissioned songs, verified public-domain works, or short user-supplied excerpts where legally appropriate; document the source and rights status for every included traditional song.
- Remaining validation: install the new APK, select actual mother/child images through Android's system picker, navigate alphabet letters, check that story pools differ across ages, and test Persian/English audio in airplane mode on the S23 FE plus the cross-device matrix.

- Follow-up audit: the live `showExpanded` path also intercepted the songs tab, so filtering only the older renderer was insufficient. The active renderer now slices the authored `songsByAge` banks directly; previous/next navigation wraps within the selected age pool. Other expanded activity banks are partitioned into non-overlapping age pools, while math keeps its dedicated progressive number sequence. This is a deterministic separation pass; final developmental appropriateness still needs educator review.
- Added the user-supplied short ball-rhyme excerpt to the 2–3-year song bank. The source excerpt is user-provided; the English lines are an original translation/adaptation.


## Follow-up hardening — 2026-12-04
- Android WebView file selection now requests local-only document access, retains persistable read permission when the provider grants it, accepts both data.getData() and the first ClipData URI, and logs whether a URI was returned. This improves compatibility with Android document/photo providers; it still requires a real-device gallery test.
- Family photo import no longer rejects a file solely because Android reports a generic application/octet-stream MIME type or omits the MIME type. Recognized image extensions remain accepted, and decoding is still required before local storage.
- Native speech now reports actual utterance start, completion, engine initialization failure, language failure, and synthesis failure back to the WebView. The UI no longer claims that audio is already playing merely because an asynchronous request was accepted.
- CI regression checks now cover persistable image URI permissions, MIME metadata fallback, native utterance progress callbacks, distinct age-band story pools, and story rendering length.
- Commits: ce1f53c (native picker/speech callbacks), 4d82e2d (photo MIME fallback and speech UI), dd5e8ae (regression checks), b0a8ef5 (generic binary MIME handling).
- Current workflow status must be checked before treating the APK as build-verified. No physical-device photo or airplane-mode audio test has been performed by this repository update.


## Interactive life-cycle module — 2026-12-04
- Replaced the single-stage life-cycle display with a circular interactive wheel. Each module opens at its first stage; next/previous controls rotate the ring with a transition, direct stage selection is available on the ring and in the stage list, and navigation wraps around at the end.
- Added sunflower, cherry tree, and ladybug life cycles alongside the existing plant, butterfly, frog, and chicken cycles. The center card presents the selected stage in Persian and English, with age-adjusted activity guidance for all five age bands.
- Added CI coverage for first-stage entry, next/previous movement, wraparound, age guidance, and all seven cycle options.
- Implementation commit: b5f4a6a (cycle data syntax fix after initial layout commit d61ae70); CI coverage commit: 5959e6c.
- The APK build and artifact verification for the final commit must complete before calling this release-ready; physical-device visual testing remains outstanding.


## UI and speech follow-up — 2026-12-05

- Reworked the home navigation into a responsive module dashboard so the learning modules are the primary home-screen content; the long child/profile form and family portrait controls are relocated into the Settings & Family drawer.
- Widened and tightened module overlays, removed the previous blanket removal of every `.actions.noPrint` block during modal preparation, and marked only the generated shared bilingual audio bar for deduplication. This preserves lesson-specific controls while ensuring one shared Persian/English audio bar is present in every module view.
- Added a visible retry action for the bundled offline speech engine. The Android bridge now retries after an initialization failure and, if Android's voice-list snapshot is stale, requests only the exact bundled female voice identifier; it does not fall back to an arbitrary device voice.
- CI regression checks now verify the relocated profile startup flow, one marked bilingual audio bar per module, and the explicit retry/voice-selection code.
- Commits: `c8a4b814` (dashboard/audio UI), `4e64fc79` and `b1f2a040` (validation updates), `c5097ea4` (native speech retry and exact voice selection), `70b2e8a9` (retry control).
- Release caveat: CI source validation is passing, but this does not prove that the ONNX engine produces audible output on the affected handset. Still required: install the latest APK, test Persian and English previews in airplane mode, verify the `started`/ `done` callbacks and actual sound, and inspect Android logcat if initialization or synthesis reports an error. Do not mark the voice requirement complete until physical-device verification succeeds.


## Family photo illustration effects — 2026-12-05

- Replaced CSS-only tint/filter styling with an offline Canvas pixel-processing pipeline for the complete uploaded photo, including the face and foreground, rather than only changing the background.
- Added posterized color regions and subtle luminance edge lines for the cartoon option, gentle local color blending for watercolor, and a brighter stylized illustration option.
- Original photo data remains the locally stored source; generated display variants are rendered from that source on demand, so switching styles does not overwrite the original.
- Processing is on-device and uses no remote service or image model. It is an artistic filter, not identity-aware generative editing; facial geometry is not intentionally changed and exact likeness is not guaranteed.
- Regression validation now checks that the photo canvas renderer, original pixel source, and whole-photo effect path remain present.
- Commits: `82874fed` (photo effects implementation), `3fcff860` (regression checks).
- Build verification: see GitHub Actions run 277 for the APK built from the validated commit.
