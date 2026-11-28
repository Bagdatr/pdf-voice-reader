# Review of task 102 (Claude)

Codex output matched the task but had problems, so Claude rewrote three files (SpeechEngine, ReaderViewModel, PlayerView).

Fixed:
1. `Button(_:systemImage:action:)` is iOS 17 only; the project targets iOS 16. Replaced with `Button { } label: { }`.
2. The view model extracted every page before speaking, so reading would start only after the whole PDF was read. Now each page is cleaned, chunked and sent to the engine as it is extracted (start after first page).
3. `Task.detached` ignores parent cancellation, so opening a second file did not stop the first extraction. Now the detached task is stored and cancelled, and stale pages are ignored with a load id.
4. Changing speed or voice called `speak` while the old utterance was still playing, which would queue instead of replace. `speak` now stops the old utterance first.
5. Pause did not clear the current utterance, so a late callback could flip `playing` back on. Pause and load now clear it.
6. Default voice used `Locale.current.identifier` (en_US); AVSpeechSynthesisVoice needs `en-US`. Now uses `currentLanguageCode()`.
7. Code was written as long single lines with semicolons. Rewritten one statement per line.

Not changed: the two test files and VoiceSettings.swift, PdfTextExtractor.swift (dense style but correct). The cloud build still has to confirm everything compiles.

## Cloud build #3 (2026-11-27)
App compiled. One failing test: `VoiceSettingsTests.testVoiceOptions` expected en-GB voices to be excluded for en-US, but the rule filters by language only (same as Android). Test expectation corrected to `["b","c","a"]` with labels `B (Premium)`, `C (Enhanced)`, `A`.
