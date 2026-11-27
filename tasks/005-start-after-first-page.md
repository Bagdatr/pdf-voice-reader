# Task 005: Start speaking after the first page

## Why
Extraction of 85 pages takes about 6 s before anything can be played. The owner wants to press Play within about 1 s of choosing a PDF. Extract page by page and let the engine start while extraction continues.

## Files
Work in the existing files under `com.pdfvoicereader.app`. One statement per line, one-line comments only. No new dependencies.

## Requirements

### 1. PdfTextExtractor
1. Add `fun extractPages(uri: Uri, onTotal: (Int) -> Unit, onPage: (PdfPage) -> Unit): Throwable?` as a `suspend` function on `Dispatchers.IO`. It opens the document once, calls `onTotal(document.numberOfPages)`, then extracts each page in order and calls `onPage(page)` right after each one. Return null on success or the error on failure. Call `ensureActive()` between pages so cancelling works.
2. Keep the old `extract` function unchanged (existing tests or callers may use it).

### 2. SpeechEngine
1. Add `fun append(newChunks: List<Chunk>)`: adds chunks to the end of the list. Make the `chunks` field `@Volatile` and replace the list (copy), never mutate it in place.
2. Add `@Volatile private var loading = false` and `fun setLoading(value: Boolean)`. When the last loaded chunk finishes in `onDone` and `loading` is true, do not set `ended`. Instead set `waiting = true` (private `@Volatile` flag) and `playing` stays true in the state.
3. In `append`, if `waiting` is true and new chunks arrived, clear `waiting` and call `speakRange(nextIndex, 0)` where `nextIndex` is the first new chunk.
4. `load(newChunks)` still resets everything and sets `waiting = false`. `stop()` and `pause()` also set `waiting = false`.

### 3. MainViewModel
1. `choose(uri)`: cancel any previous extraction job (keep a `Job` field). Reset state, call `engine.load(emptyList())`, `engine.setLoading(true)`.
2. Call `extractPages`. In `onTotal` set `pages` in state. In `onPage` clean the text, chunk it with the running index (same as now), update `characters`, append to `state.chunks` and call `engine.append`. Use `withContext(Dispatchers.Main)` or `launch` on the main scope for state updates so state is only changed from the main thread.
3. Status text: `Loading page X of Y...` while running; when finished `Ready: Y pages, N sentences`. Set `extractionMs` when finished. Call `engine.setLoading(false)` at the end (also on failure or cancel). If the first page has no readable text, keep going; only report `No readable text found in this PDF` at the end if there are zero chunks.
4. Failure: status `Could not open this PDF`.
5. Page navigation uses only loaded chunks. If the owner jumps to a page not loaded yet, `goToPage` goes to the last loaded chunk (existing `firstIndexOfPage` behaviour). Leave as is.

### 4. MainActivity
1. Show the chunk UI as soon as `state.chunks` is not empty (already so). Show the status line while loading. No other UI change.

## Unit tests
Add or extend tests only for pure logic you can test without Android. If nothing pure is added, say so in the result.

## Acceptance checks
1. Choosing an 85-page PDF shows the first sentence and allows Play in about 1 s; status shows loading progress.
2. Reading continues through the pages while extraction finishes; reaching the end of loaded text waits and then continues instead of stopping.
3. Choosing another PDF while loading cancels the first one cleanly.
4. `./gradlew test` and `./gradlew assembleDebug` pass (if Gradle can't run, report DONE_UNVERIFIED per AGENTS.md).

Write `results/005-result.md` using `tasks/TEMPLATE.md`.
