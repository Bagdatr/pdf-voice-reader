# Task 003: Exact resume, better chunking, page navigation

## Why
Owner test of task 002 on a real 85-page book PDF:
- Play after Pause restarted from far back instead of the spot where it paused.
- Front matter pages are read in long run-on chunks (lines without sentence punctuation merge into one huge chunk), so a "restart of the sentence" sounds like restarting the book.
- The owner needs to jump past front matter by page.
Also fixes the review items in `results/002-review.md`.

## Files
Work in the existing files under `com.pdfvoicereader.app`. Rewrite the files you touch in readable style: one statement per line, no semicolon-joined statements, no long one-line functions. No new dependencies.

## Requirements

### 1. SentenceChunker (text/SentenceChunker.kt)
1. Target chunk length 150 to 400 characters. Hard maximum 600 characters.
2. Split at sentence ends (`.`, `!`, `?` followed by whitespace) and at paragraph breaks (blank line). Never merge chunks across a paragraph break.
3. Merge consecutive short sentences only while the merged length stays at or under 400 characters.
4. Any piece longer than 600 characters (including text with no sentence punctuation at all) is split at the last space at or before position 600; if there is no space, split at 600.
5. Never lose text; never return empty chunks; keep order.

### 2. Exact resume (speech/SpeechEngine.kt)
1. Override `onRangeStart(utteranceId, start, end, frame)` in the `UtteranceProgressListener` (API 26). Keep the latest `start` for the chunk being spoken, converted to an absolute offset inside the chunk text.
2. When speaking a chunk from an offset, speak `chunk.text.substring(offset)` and remember the offset as the base, so later `onRangeStart` values (which are relative to the spoken string) become `base + start`.
3. `pause()` stores the resume offset: the absolute offset of the last reported word start (0 if the engine reported none).
4. `play()` after a pause with no index change speaks the current chunk from the stored offset. Any change of index (next, previous, page jump, loading a new document) resets the offset to 0.
5. Utterance ids look like `chunk-<index>` or `chunk-<index>-from-<offset>`. Parse the index with a regex; ignore ids that do not match.
6. In `onDone`, ignore the callback unless its chunk index equals the current index and speech has not been stopped.
7. If playback reached the end of the document, `play()` starts again from the first chunk.
8. `next()` and `previous()` move to the adjacent chunk and keep speaking only if speech was playing. If paused, they only move the position (the screen shows the new sentence) and do not start speaking.
9. Add `seekTo(index: Int)` with the same playing/paused behaviour as `next()`.

### 3. Page navigation
1. New pure object `text/PageNavigator` with functions over `List<Chunk>`:
   - `firstIndexOfPage(chunks, page)`: index of the first chunk whose page is at least `page`; the last index if none.
   - `nextPageStart(chunks, currentIndex)`: first index whose page is greater than the current chunk's page; the last index if none.
   - `previousPageStart(chunks, currentIndex)`: first index of the page before the current chunk's page; 0 if already on the first page that has chunks.
2. In `MainViewModel`: `nextPage()`, `previousPage()`, `goToPage(page: Int)`, using `PageNavigator` and `engine.seekTo`.
3. UI, below the sentence controls: text `Page X of Y` (X = page of the current chunk, Y = total pages), buttons `Prev page` and `Next page`, and a small numeric text field with a `Go` button that jumps to the typed page. Invalid or empty input is ignored.
4. Keep the layout simple and the existing controls working. Tap targets at least 48dp high.

### 4. Small fixes
1. MainViewModel cleans each page once (reuse the cleaned text for chunking and for the character count).
2. Remove the unused `speakTestSentence` only if nothing uses it; otherwise leave it.

## Unit tests (JUnit, pure Kotlin)
- SentenceChunker: no chunk over 600 for a 3,000-character text with no punctuation; short sentences merged but never over 400; paragraph break never merged across; mixed short and long pieces; no text lost; empty input.
- TextCleaner: keep the existing tests; add one for a hyphen that must not be joined mid-line ("well-known").
- PageNavigator: next, previous, first-of-page, jump past the end, document with a page that has no chunks.

## Acceptance checks
1. `./gradlew assembleDebug` and `./gradlew test` succeed, or follow the `DONE_UNVERIFIED` rule in `AGENTS.md`.
2. List each requirement above as PASS, FAIL or NOT CHECKED in the result file.
3. State anything about `onRangeStart` behaviour you could not confirm without a device.

## Out of scope
Faster extraction or streaming pages (task 004), background playback, notification, database, saved position, speed or voice settings, skipping front matter automatically.
