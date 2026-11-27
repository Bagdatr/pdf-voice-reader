# Task 007: Recent files list and saved reading position

## Why
When the owner closes the app and chooses the same PDF again, reading starts from the beginning. He wants a list of recent PDFs and to continue where he stopped (position = sentence index plus word offset inside the sentence).

## Dependencies
- Add only `testImplementation("org.json:json:20231013")` (so the JSON code can be unit tested on the JVM). No other new libraries.

## Files and style
New package `com.pdfvoicereader.app.library`. One statement per line, one-line comments only.

### 1. `LibraryEntry.kt` (pure Kotlin, no Android imports)
1. `data class LibraryEntry(val uri: String, val name: String, val chunkIndex: Int, val charOffset: Int, val page: Int, val totalPages: Int, val lastOpened: Long)`.
2. `object LibraryJson` with `fun encode(entries: List<LibraryEntry>): String` and `fun decode(text: String): List<LibraryEntry>` using `org.json` (`JSONArray` / `JSONObject`). `decode` returns an empty list for blank or invalid text (catch the exception).
3. `object LibraryList` with `fun upsert(entries: List<LibraryEntry>, entry: LibraryEntry, max: Int = 20): List<LibraryEntry>`: remove any existing entry with the same `uri`, put the new entry first, keep at most `max`. Sorted newest first by `lastOpened` is NOT needed; order is "most recently upserted first".

### 2. `LibraryStore.kt` (Android)
1. `class LibraryStore(context: Context)` keeps a file `library.json` in `context.filesDir`.
2. `suspend fun load(): List<LibraryEntry>` and `suspend fun upsert(entry: LibraryEntry)`; both run on `Dispatchers.IO`; `upsert` uses `LibraryList.upsert` and writes the whole file. Guard with a `Mutex`.

### 3. SpeechEngine
1. `fun restore(index: Int, offset: Int)`: call `stop()`, then set `currentIndex = index.coerceIn(chunks.indices)` and `resumeOffset = offset` and `ended = false` without starting speech. Do nothing if `chunks` is empty.
2. `fun currentOffset(): Int`: returns `latestWordOffset` while playing, otherwise `resumeOffset`.

### 4. MainViewModel
1. Add `LibraryStore` and `ReaderState.library: List<LibraryEntry>` (default empty). Load it in `init`.
2. `choose(uri: Uri)`: keep the current behaviour, and also: remember `currentUri = uri.toString()`; find an existing entry with the same uri; if found remember its `chunkIndex` and `charOffset` as the position to restore. After each page is appended, if a restore is pending and `chunks.size > savedIndex` then call `engine.restore(savedIndex, savedOffset)` once and clear the pending flag. Do not auto-play.
3. Save the position: call a private `savePosition()` when the current sentence index changes, when playback pauses, and in `onCleared`. It builds a `LibraryEntry` (uri, file name, `engine` current index, `engine.currentOffset()`, page of the current chunk, total pages, `System.currentTimeMillis()`) and calls `LibraryStore.upsert`. Skip saving if no document is loaded or no chunks yet. Throttle: when the index changes, save at most once every 3 seconds; always save on pause.
4. Update `state.library` after each save.
5. `fun openFromLibrary(entry: LibraryEntry)` calls `choose(Uri.parse(entry.uri))`.
6. `choose` must be given persistable access first: do that in MainActivity (below).

### 5. MainActivity
1. In the picker callback, before `vm.choose(uri)`, call `contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)` inside `try/catch` (ignore failures).
2. When no document is loaded (`state.chunks.isEmpty()`), show a heading `Recent files` and a `LazyColumn` of entries (max 20): file name and `Page X of Y` in small text; tapping a row calls `vm.openFromLibrary(entry)`. If a row's open fails the existing "Could not open this PDF" status shows. Show nothing if the list is empty.
3. Keep every existing control as it is.

### 6. Tests
`LibraryTest` in `src/test/.../library/`: encode/decode round trip; decode of `""` and of `"not json"` returns empty; `upsert` replaces same uri, puts it first, and caps at `max`.

## Acceptance checks (owner tests on the phone)
1. Read a PDF for a minute, pause, close the app completely, open the app: the file is in Recent files.
2. Tap it: sentence and page are where he stopped; Play continues from the same word area.
3. Choosing the same file with Choose PDF also resumes.
4. A file that was moved or deleted shows "Could not open this PDF" and the app does not crash.
5. `./gradlew test` and `./gradlew assembleDebug` pass (if Gradle can't run, report DONE_UNVERIFIED per AGENTS.md).

Write `results/007-result.md` using `tasks/TEMPLATE.md`.
