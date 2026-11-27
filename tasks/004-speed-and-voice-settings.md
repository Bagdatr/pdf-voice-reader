# Task 004: Speed and voice settings

## Why
Owner wants to change reading speed and pick a voice (male or female where possible). Also fixes small speech issues found in `results/003-review.md`.

## Dependencies to add (only this)
- `androidx.datastore:datastore-preferences:1.0.0`

## Files
Work in the existing files under `com.pdfvoicereader.app`. One statement per line, readable style, one-line comments only.

## Requirements

### 1. Pure logic (new package `settings`, no Android imports, unit tested)
1. `data class VoiceInfo(val name: String, val localeTag: String, val offline: Boolean, val quality: Int)`.
2. `data class VoiceOption(val name: String, val label: String)`.
3. `object VoiceOptions` with `fun build(voices: List<VoiceInfo>, languageTag: String): List<VoiceOption>`:
   - keep only voices whose language (the part before `-` or `_` in `localeTag`) equals the language of `languageTag`;
   - keep offline voices only (`offline == true`);
   - sort by `quality` descending, then by `name`;
   - label = a readable name made from the locale and an index, for example `English (US) voice 1`; if `name` contains `female` (case-insensitive) add ` - female`, otherwise if it contains `male` add ` - male`; check `female` first because it contains `male`. Do not guess a gender when the name has neither word.
4. `object SpeedRange` with `MIN = 0.5f`, `MAX = 2.0f`, `STEP = 0.1f`, `DEFAULT = 1.0f` and `fun clamp(value: Float): Float` that clamps and rounds to one decimal.

### 2. SpeechEngine
1. `fun setRate(rate: Float)`: store the clamped rate, call `tts.setSpeechRate(rate)`. If speech is playing, restart the current sentence from the latest word offset using the existing resume mechanism so the new speed is heard at once.
2. `fun voices(): List<VoiceInfo>`: map `tts.voices` to `VoiceInfo` (`name`, `locale.toLanguageTag()`, `!isNetworkConnectionRequired`, `quality`). Return an empty list if `tts.voices` is null.
3. `fun setVoice(name: String)`: find the voice by name in `tts.voices` and call `tts.setVoice(it)`. Ignore an unknown name. Same restart-if-playing behaviour as `setRate`.
4. `fun preview()`: speak the fixed sentence `This is how this voice sounds.` with `QUEUE_FLUSH` and an utterance id `preview`. Stop any reading first, without losing the reading position. The preview must not trigger the chunk callbacks (ids that do not match `chunk-...` are already ignored).
5. State exposes the selected voice name and rate (add fields to `SpeechState`: `rate: Float`, `voiceName: String?`).
6. Fix: ignore `onStart` when speech is stopped.
7. Fix: mark the fields written from callback threads (`stopped`, `resumeOffset`, `spokenBase`, `latestWordOffset`) `@Volatile`.
8. Fix: in `onError`, set `playing = false`.

### 3. Saving settings
1. New class `settings/SettingsStore` using DataStore Preferences: keys `speech_rate` (Float) and `voice_name` (String). Provide `suspend` or Flow-based read and `suspend fun save(...)`.
2. On app start the ViewModel reads the saved values, then applies them with `setRate` and `setVoice` once the engine is ready (`state.ready` is true). If the saved voice is no longer installed, keep the default voice.
3. Save a new value whenever the user changes the rate (when the slider is released) or picks a voice.

### 4. UI
1. A button `Voice settings` on the main screen, placed under `Choose PDF`.
2. It opens a Material 3 `AlertDialog` containing:
   - text `Speed: 1.0x` and a `Slider` from `SpeedRange.MIN` to `SpeedRange.MAX`, with steps so it moves by `SpeedRange.STEP`;
   - a scrollable list of voices from `VoiceOptions.build(...)` using the device language (`Locale.getDefault().toLanguageTag()`), one row each with a `RadioButton` and the label; the selected voice is checked;
   - a `Preview` button that calls `preview()`;
   - a `Close` button.
3. If the list of voices is empty, show the text `No offline voices found for this language. Install one in Android text-to-speech settings.`
4. Rows and buttons at least 48dp high.

## Unit tests (JUnit, pure Kotlin)
- VoiceOptions: language filter (`en-US` and `en-GB` kept for `en-US`, `fr-FR` dropped), network voices dropped, sort order, `female` is labelled before `male`, a name with neither word gets no gender text, empty input.
- SpeedRange: clamp below, above, rounding (1.26f becomes 1.3f).

## Acceptance checks
1. `./gradlew assembleDebug` and `./gradlew test` succeed, or follow the `DONE_UNVERIFIED` rule in `AGENTS.md`.
2. List each requirement above as PASS, FAIL or NOT CHECKED in the result file.
3. Note anything about voice names or the `quality` values you could not confirm without a device.

## Out of scope
Cloud voices, gender detection beyond the name check, per-document settings, faster extraction, background playback, layout polish of the reading screen.
