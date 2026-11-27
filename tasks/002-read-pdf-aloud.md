# Task 002: Pick a PDF and read it aloud

## Goal
The app lets the user pick a PDF, extracts its text, splits it into sentence chunks and reads them aloud with play, pause, previous and next. Phase 1 of `docs/plan.md`. The screen stays on while testing; background playback comes later.

## Dependencies to add (only these)
- `com.tom-roush:pdfbox-android:2.0.27.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3`
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.6.2`
- `androidx.lifecycle:lifecycle-runtime-compose:2.6.2`
- test only: `junit:junit:4.13.2`

If PdfBox-Android fails to resolve or build, stop and report `BLOCKED`. Do not swap libraries.

## Package layout (under `com.pdfvoicereader.app`)
- `pdf/PdfTextExtractor`: extracts text per page.
- `text/TextCleaner`, `text/SentenceChunker`, `text/Chunk`: pure Kotlin, no Android imports, unit tested.
- `speech/SpeechEngine`: extend the existing class.
- `ui/MainViewModel` and `MainActivity` (Compose screen).

## Requirements

### PdfTextExtractor
1. Input: a `Uri` (from the document picker) and a `ContentResolver`. Open the stream, load with PdfBox-Android, close everything when done. Call `PDFBoxResourceLoader.init(context)` once at app start.
2. Use `PDFTextStripper` with `sortByPosition = true`, one page at a time (set start page and end page).
3. Return a list of pages: page number (starting at 1) and raw text.
4. Run on a background dispatcher, never on the main thread. Report failure (corrupt, password-protected, unreadable) as a result type, not a crash.

### TextCleaner (pure function)
Input: raw text of one page. Output: cleaned text.
1. Fix words split by a hyphen at a line end ("infor-\nmation" becomes "information"). Only when the hyphen is directly followed by a line break and a lowercase letter.
2. Remove lines that contain only digits (page numbers). Do not remove anything else. No header or footer removal yet.
3. Join lines of the same paragraph into one line with single spaces; keep blank lines as paragraph breaks.
4. Collapse repeated spaces and trim.

### SentenceChunker (pure function)
Input: cleaned text and page number. Output: `List<Chunk>` where `Chunk(page: Int, indexInDocument: Int, text: String)`; the caller sets document-wide indices.
1. Split at sentence ends (`.`, `!`, `?` followed by whitespace) and at paragraph breaks.
2. Target 200 to 500 characters per chunk: merge very short sentences, split overlong ones at a space. No chunk may exceed 1000 characters.
3. Never return empty chunks. Keep the original order. Do not drop any text.

### SpeechEngine (extend)
Keep the existing test-sentence method. Add:
1. `load(chunks: List<Chunk>)`.
2. `play(fromIndex: Int)`: speaks the chunk at that index and continues to the end. Queue at most 5 chunks ahead and refill as chunks finish.
3. `pause()`: stops speech and remembers the chunk that was being spoken. `play(current)` after a pause restarts that chunk from its beginning.
4. `next()` and `previous()`: move to the adjacent chunk and keep playing if playing.
5. Use utterance ids that contain the chunk index. Use `UtteranceProgressListener` to publish the current chunk index and the end of the document.
6. After `stop()`, ignore callbacks from chunks that were cancelled, so the index never jumps.
7. Expose state to the UI as a Kotlin `StateFlow`: ready, offline voice, current index, playing.

### UI (single screen, Compose, Material 3)
1. Button `Choose PDF` opening the document picker for `application/pdf` (`ActivityResultContracts.OpenDocument`).
2. After choosing: show file name, then status text: `Reading PDF...`, then `Ready: N pages, M sentences`, or `No readable text found in this PDF`, or `Could not open this PDF`.
3. Show measurements in small text after extraction: extraction time in milliseconds, page count, total characters.
4. Show the current sentence in large text (scrollable if long) and `Sentence X of Y`.
5. Buttons: `Previous`, `Play` / `Pause` (one toggle button), `Next`. Large, easy to tap.
6. Keep the existing "Voice ready" and "Offline voice" lines at the bottom.
7. Survive screen rotation without restarting speech or losing the loaded document (hold state in the ViewModel).

## Unit tests (JUnit, pure Kotlin)
- TextCleaner: hyphen fix, page-number line removal, line joining, a hyphen that must not be joined (for example "well-known" mid-line).
- SentenceChunker: normal paragraph, very short sentences merged, a 3,000-character sentence split under the 1,000 limit, empty input gives no chunks, no text lost (joined chunk text equals cleaned text ignoring whitespace).

## Acceptance checks
1. `./gradlew assembleDebug` and `./gradlew test` succeed (or follow the `DONE_UNVERIFIED` rule in `AGENTS.md`).
2. No code on the main thread blocks on PDF reading.
3. State the PdfBox-Android version resolved and anything surprising about it.
4. List each requirement above as PASS, FAIL or NOT CHECKED in the result file.

## Out of scope
Background playback, foreground service, notification, database, library, saved position, speed or voice settings, sleep timer, OCR, header and footer removal, Hilt, theming.
