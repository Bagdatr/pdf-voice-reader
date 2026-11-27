# Review of task 005 (start after first page)

Reviewed by Claude, 2026-10-28. Codex status: DONE_UNVERIFIED. No compile errors found by reading.

## Fixed by Claude
- SpeechEngine: if reading reached the end of loaded text and extraction then finished, state stayed "playing" forever. setLoading(false) now ends playback when waiting.
- SpeechEngine: race between the TTS thread (onDone) and append() could leave it waiting with new text available. Both now run under one lock.
- MainViewModel: pages queued from an abandoned PDF could be appended into the next PDF. Added a generation check.

## Notes
- Dead code: the CancellationException branch in choose() never runs (harmless).
- Page navigation only knows loaded pages; jumping to a page not loaded yet goes to the last loaded sentence.
- Not yet tested on the phone.
