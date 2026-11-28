# Task 104 (iOS): Library, saved position, open PDFs from other apps

## Why
Tasks 101 to 103 are verified by the cloud build. This task ports the Android library features (tasks 007, 009, 011 behaviour): picked PDFs are copied into the app, a Recent files list remembers the position of each, reopening resumes at the exact word, and PDFs shared or opened from other apps (WhatsApp, Files, Mail) open in the reader.

Already done by the architect, do not change: `ios/project.yml` now declares the app as a PDF viewer (`CFBundleDocumentTypes` for `com.adobe.pdf`, `LSSupportsOpeningDocumentsInPlace: false`), so iOS offers the app in the "Open in" and share sheets and hands over a copy of the file.

## Read first
`AGENTS.md`, `DECISIONS.md`, all current iOS files in `ios/PDFVoiceReader/` (reviewed by the architect, keep their style: one statement per line, one-line comments, main thread for all state), and the Android versions: `library/LibraryEntry.kt`, `library/LibraryStore.kt`, `ui/SharedPdf.kt`, `ui/MainViewModel.kt` (the `choose`, `savePosition`, `restorePending` logic and its comments, they record real bugs that were fixed), `ui/LibraryScreen.kt`, and test `app/src/test/java/com/pdfvoicereader/app/library/LibraryTest.kt`.

## Rules
- iOS 16 APIs only, Swift 5 language mode, Apple frameworks only. `NavigationStack` and `.navigationDestination(isPresented:)` are fine (iOS 16). No `@Observable`, no `Button(_:systemImage:)`, nothing iOS 17+.
- Do not edit `ios/project.yml` or the workflow. Do not change `Text/`, `PDF/`, `Settings/`, `Timer/` files, `AudioSessionObserver`, or `NowPlayingController`.
- iOS changes the app container path when the app is updated, so NEVER store absolute file paths or URLs. Store only the stored file name and resolve it at runtime.

## Files to create or change (under `ios/PDFVoiceReader/`)

### 1. `Library/LibraryEntry.swift`
- `struct LibraryEntry: Codable, Equatable` with `fileName: String` (stored file name, the unique key), `name: String` (display name), `chunkIndex: Int`, `charOffset: Int`, `page: Int`, `totalPages: Int`, `lastOpened: Double` (seconds since 1970).
- `enum LibraryJson { static func encode(_ entries: [LibraryEntry]) -> String; static func decode(_ text: String) -> [LibraryEntry] }` using `JSONEncoder` / `JSONDecoder`; decode returns `[]` for blank or invalid text (same as Kotlin).
- `enum LibraryList { static func upsert(_ entries: [LibraryEntry], _ entry: LibraryEntry, max: Int = 20) -> [LibraryEntry] }`: new entry first, remove the older entry with the same `fileName`, cap at `max`.

### 2. `Library/PdfFileStore.swift`
`struct PdfFileStore` with `init(root: URL)` (tests pass a temp folder) and `static func appDefault() -> PdfFileStore` using `Application Support/PDFs` (create the folder with `FileManager.createDirectory(withIntermediateDirectories: true)`; add `isExcludedFromBackup` is not needed).
- `func importFile(from source: URL) throws -> String` returns the stored file name. Call `source.startAccessingSecurityScopedResource()` and stop afterwards. Name rule: take `source.lastPathComponent`, replace every character not in `[A-Za-z0-9._-]` with `_`, append `.pdf` if it does not end with `.pdf` (case-insensitive). If a file with that name already exists in the folder: when its content is identical (`FileManager.contentsEqual(atPath:andPath:)` against the source) reuse the name without copying; otherwise try `name-2.pdf`, `name-3.pdf`, and so on until a free name or an identical file is found. Copy with `FileManager.copyItem`.
- `func url(forFileName name: String) -> URL` and `func exists(_ name: String) -> Bool` and `func delete(_ name: String)`.

### 3. `Library/LibraryStore.swift`
`final class LibraryStore` with `init(fileURL: URL, files: PdfFileStore)` and `static func appDefault() -> LibraryStore` (file `library.json` in Application Support).
- `func load() -> [LibraryEntry]`: read the file and decode (empty list when missing). Also drop entries whose stored PDF no longer exists.
- `func upsert(_ entry: LibraryEntry) -> [LibraryEntry]`: load, apply `LibraryList.upsert`, write atomically (`Data.write(to:options: .atomic)`), delete the stored PDFs of entries that were dropped by the cap (not the one being upserted), and return the new list. Files are tiny, doing this synchronously on the main thread is fine.

### 4. `Speech/SpeechEngine.swift` (small addition)
Add `func restore(index: Int, offset: Int)`: if there are no chunks return; stop speech (no play), set `currentIndex` to the clamped index, `ended = false`, `playing = false`, `resumeOffset = offset`, `latestWordOffset = offset`. Port of Kotlin `restore`. Do not change anything else in the engine.

### 5. `ViewModel/ReaderViewModel.swift` (extend)
- `@Published var library: [LibraryEntry]` loaded from `LibraryStore` in `init`.
- `func openExternal(url: URL)`: for a file chosen in the picker or opened from another app. Import with `PdfFileStore.importFile`, catch errors and set `errorMessage = "Could not open this PDF"`, then call `load(fileName:displayName:)`. The display name is the original file name without extension.
- `func openEntry(_ entry: LibraryEntry)`: `load(fileName: entry.fileName, displayName: entry.name)`.
- `private func load(fileName: String, displayName: String)`: this is the old `open(url:)` body, reading from `files.url(forFileName:)` (no security scoped access needed any more, remove that code). If the same `fileName` is already loaded completely, do nothing (reattach: just keep playing). Track `currentFileName`. Port the Android guards: set `currentFileName = nil` while the new document loads so positions are never saved under the wrong file; set it again when loading starts for the new document; `pendingRestore = library.first { $0.fileName == fileName }`.
- Restore flow in `handlePage`: when `pendingRestore` is set and `chunks.count > saved.chunkIndex`, call `engine.restore(index: saved.chunkIndex, offset: saved.charOffset)`, clear `pendingRestore`, set `started = true`, then `engine.play()`. When `pendingRestore` is nil keep the current behaviour (start at chunk 0 after the first page that has chunks). In `handleFinished`, if `pendingRestore` is still set (saved index beyond the text), clear it and start from 0 if there are chunks and `started` is false.
- `func savePosition()`: guard `currentFileName`, non-empty `chunks`, and `pendingRestore == nil`; build the `LibraryEntry` (index clamped, `engine.currentOffset()`, the chunk's page, `totalPages`, now) and `library = store.upsert(entry)`.
- Save triggers: when the engine stops playing (pause, sleep timer, end), when `engine.currentIndex` changes but at most once per 3 seconds, and when the app leaves the foreground (see ContentView). Use the existing `engine.objectWillChange` sink with `DispatchQueue.main.async` and compare against remembered `lastObservedIndex` and playing state, as in Android.
- Keep `nowPlaying` updates working (title now comes from the display name).

### 6. Screens
- `Views/LibraryView.swift`: port of `LibraryScreen.kt`. Title "PDF Voice Reader", a large `Choose PDF` button (file importer, `.pdf`, calls `model.openExternal` then shows the player), a "Now playing" card when `model.chunks` is not empty (file title and `Page X of Y`, tap shows the player), "Recent files" list from `model.library` (name up to two lines, `Page X of Y`, a `ProgressView(value:)` of page / totalPages, row min height 72, tap calls `model.openEntry` and shows the player), and the text "No files yet. Tap Choose PDF." when empty.
- `Views/PlayerView.swift`: remove the `Open PDF` button and the file importer from the player (opening happens in the library), keep everything else. Add `.navigationTitle` empty and the standard back button so the user can return to the library.
- `ContentView.swift`: `NavigationStack { LibraryView(model: model, showPlayer: $showPlayer) }` with `.navigationDestination(isPresented: $showPlayer) { PlayerView(model: model) }`. Own the view model as `@ObservedObject` passed from the app.
- `PDFVoiceReaderApp.swift`: create `@StateObject private var model = ReaderViewModel()`, pass it to `ContentView(model: model)`, and add `.onOpenURL { url in model.openExternal(url: url); showPlayer = true }` (keep `showPlayer` state in `ContentView`, so use `.onOpenURL` inside `ContentView`), and `@Environment(\.scenePhase)` with `.onChange(of: scenePhase) { phase in if phase != .active { model.savePosition() } }`.

## Tests (folder `ios/PDFVoiceReaderTests/`)
- `LibraryTests.swift`: ports of every test in `LibraryTest.kt` (round trip, invalid text is empty, upsert replaces moves and caps) with the new field names (`fileName` as key).
- `PdfFileStoreTests.swift` using a unique temp folder as `root`: importing a file with spaces and a missing `.pdf` extension gives a sanitized `.pdf` name; importing the same file twice returns the same name and leaves one file; a different file with the same name gets `-2`; `exists` and `delete` behave.
- `LibraryStoreTests.swift`: with temp folder, `upsert` persists across a new `LibraryStore` instance, and an entry whose PDF was deleted is dropped by `load`.

## Acceptance checks
Cannot be run here. The owner pushes and the cloud build must show: the app builds and all tests pass. In the result file list every file created or changed, mention any API you were unsure about, and describe how each Android guard was ported.

Mark the status `DONE_UNVERIFIED`. Write `results/104-result.md` using `tasks/TEMPLATE.md`.
