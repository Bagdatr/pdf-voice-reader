# Review of task 004 (speed and voice settings)

Reviewed by Claude, 2026-10-28. Codex status: DONE_UNVERIFIED.

## Fixed by Claude (definite compile/test errors)
- SpeechEngine.kt: SpeechState was missing two commas after `ended` and `rate`. Would not compile.
- VoiceSettings.kt: SpeedRange.clamp truncated (toInt) instead of rounding; slider values like 0.8999999 became 0.8 and the test `clamp(1.26f) == 1.3f` would fail. Now uses Math.round.

## Good
- Voice list: offline only, same language as device, sorted by quality; speed 0.5-2.0 persisted in DataStore; settings applied once TTS is ready; speed/voice change restarts the current sentence from the last spoken word; onStart ignored when stopped; @Volatile fields; onError resets playing.

## Known limitations / for later
- Gender label is name-based only. Google voice names (e.g. en-us-x-iom-local) usually contain no "male/female", so most voices will show as "En voice 1, 2, 3". Owner should pick by pressing Preview. Real gender detection is not possible via the Android API.
- Preview plays the currently selected voice; selecting a voice does not auto-preview.
- Possible race: old utterance's onDone arriving after `stopped` is reset to false (restart on speed change) could skip to the next sentence. Watch for it in testing.
- LazyColumn inside AlertDialog: check it scrolls on the phone.
