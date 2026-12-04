# Offline voice architecture for Donyaye Koochoolooha

## Product requirements
- Persian and English speech must work without network access after installation.
- No separate TTS app or first-run model download.
- A warm, natural female educator voice is the target for both languages.
- Speech rate, pauses, and phrasing should adapt to the selected age band (1–2 through 5–6).
- Text and child profile data must remain on-device.

## Important voice-model constraint
The currently discoverable public Piper Persian catalog lists Persian models, but the listed speakers are male; it does not provide a verified female Persian voice suitable for the requested educator persona. Do not label a male voice as female or claim the requested voice has been delivered. A genuine female Persian voice requires a properly licensed female-speaker corpus/model or a commissioned recording and model-training process. Verify the model card, speaker identity description, redistribution terms, and commercial-use permissions before bundling.

## Target implementation
1. Use an embedded on-device neural TTS runtime (Sherpa-ONNX/Piper-compatible) inside the app process, not a separately installed Android TTS engine.
2. Bundle the Persian and English model files, tokenizer/phonemizer assets, and runtime libraries in the APK (or split APK delivery controlled by the app store, not a separate user-installed app). No runtime network permission should be needed for speech.
3. Detect script/language per utterance (fa vs en) and route to the matching bundled model.
4. Use a single friendly educator persona where licensed models permit it. Do not pitch-shift a male model and market it as a female voice.
5. Apply age profiles to pacing and pause lengths: 1–2 slow/short; 2–3 slow and playful; 3–4 conversational; 4–5 expressive; 5–6 clear and story-like. Keep pitch within the trained voice's safe range.
6. Generate audio off the UI thread, cache short repeated phrases locally, and stop/cancel queued speech when navigating away.
7. Provide a built-in audio self-test and a truthful status: ready, model missing, unsupported language, or synthesis error. Remove install-voice buttons that send users to external TTS settings once the bundled engine is complete.

## Release gates
- Verify offline mode with airplane mode enabled after a clean install.
- Test Persian and English separately on at least one API 23+ Samsung device and one mid-range Android device.
- Confirm the APK contains the model assets and all required native ABIs.
- Measure cold-start memory, synthesis latency, APK size, and audio quality.
- Do not publish a release or claim success until both languages actually play on physical devices.

## Content and growth roadmap
- Expand every learning module to at least 40 distinct, age-appropriate items. Modules that benefit from greater depth may contain more than 40. Count only genuinely distinct items (not renamed duplicates or trivial wording variations); each item should include meaningful learning content and an age-appropriate activity. Validate item counts automatically in CI.
- Replace prose mislabeled as poetry with original metrical children's poems. Each poem must be checked aloud for meter, rhyme, natural diction, and age suitability. Do not reproduce copyrighted poems; use published collections only as research inspiration and cite sources in the app.
- Add a circular/radial growth visualization based only on recorded observations. Missing observations must be shown as missing, not scored as zero. Keep the report observational and non-diagnostic.