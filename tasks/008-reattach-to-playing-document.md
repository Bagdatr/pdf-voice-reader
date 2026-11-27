# Task 008: Reopen the app without reloading the playing document

## Why
The owner closed the app while it kept reading (background service), reopened it, and tapped the file in Recent files. Reading continued, but all pages were extracted again from page 1. When the same document is already loaded in the running process, the screen must show it at once without reloading or interrupting speech. Also the first frame showed "Voice not available" because the screen state starts from a default speech state.

## Files and style
Existing files under `com.pdfvoicereader.app`. One statement per line, one-line comments only. No new dependencies.

## Requirements

### 1. `ReaderHolder` (speech/ReaderHolder.kt)
1. Add `data class LoadedDocument(val uri: String, val name: String, val pages: Int, val characters: Int, val chunks: List<Chunk>, val complete: Boolean, val extractionMs: Long)`.
2. Add `@Volatile var document: LoadedDocument? = null` to `ReaderHolder`.

### 2. MainViewModel
1. Start the screen state with the real speech state: `MutableStateFlow(ReaderState(speech = engine.state.value))`. This must be declared after `engine`.
2. Keep `ReaderHolder.document` up to date while a document loads: set it in `choose` right after the state reset (uri, name, pages 0, empty chunks, `complete = false`); update it after each page is appended (pages, characters, chunks); and at the end of extraction set `complete = true` and `extractionMs`. Only do this when the generation still matches.
3. On `init`, after the existing setup, if `ReaderHolder.document` is not null:
   - if `complete` is true: set the state from it (`fileName`, `pages`, `characters`, `chunks`, `extractionMs`, `status = "Ready: N pages, M sentences"`) and set `currentUri` to its uri. Do not call `engine.load`, do not restart speech, do not set `restorePending`.
   - if `complete` is false (extraction was cut off when the screen closed): call `choose(Uri.parse(document.uri))` to load it again.
4. In `choose(uri)`: if `ReaderHolder.document` has the same uri and `complete` is true, then do the same as step 3 for the complete case and return. Do not reload, do not touch the speech engine. Otherwise keep the current behaviour.
5. When the `choose` job is cancelled (new file chosen), nothing else changes.

### 3. Do not change
Playback service, notification, engine logic, library saving, UI layout.

## Acceptance checks (owner tests on the phone)
1. Play a PDF, swipe the app away (it keeps reading), open the app from the phone menu: the player screen shows the same document, page and sentence at once, status `Ready: ...`, speech not interrupted, no page-by-page loading.
2. Tap the same file in Recent files while it is loaded: no reload.
3. Choosing a different PDF still loads normally.
4. After a full phone restart or Force stop, Recent files still resumes the saved position (loads again, that is fine).
5. First screen shows `Voice ready` when the engine is ready.
6. `./gradlew test` and `./gradlew assembleDebug` pass (if Gradle can't run, report DONE_UNVERIFIED per AGENTS.md).

Write `results/008-result.md` using `tasks/TEMPLATE.md`.
