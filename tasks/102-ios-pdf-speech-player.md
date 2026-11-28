# Task 102 (iOS): Open a PDF, read it aloud, basic player screen

## Why
Task 101 is verified: the cloud build is green and all text-pipeline tests pass. This task adds the first working iOS reader: pick a PDF, extract text page by page, start speaking after the first page, and show a simple player. Background audio, lock screen, library, saved position and sleep timer come in later tasks (103, 104), so do not add them.

## Read first
`AGENTS.md` (iOS rules), `DECISIONS.md` (iOS section), and the Android versions you are porting: `speech/SpeechEngine.kt`, `pdf/PdfTextExtractor.kt`, `settings/VoiceSettings.kt`, `ui/MainViewModel.kt` (only the open-file and append-chunks flow), `ui/PlayerScreen.kt` (layout idea only).

## Rules for this task
- iOS 16 APIs only. The project compiles in Swift 5 language mode: do not use Swift 6 only features, no `@Observable`, no Swift Regex.
- Use only Apple frameworks: SwiftUI, PDFKit, AVFoundation, UniformTypeIdentifiers, Foundation. No new dependencies.
- Do not edit `ios/project.yml`, the workflow, or the 101 files, except `ContentView.swift` which you replace.
- Keep all `SpeechEngine` state changes on the main thread. AVSpeechSynthesizer delegate methods must hop to main with `DispatchQueue.main.async` before touching state.
- Every length and offset is in UTF-16 units (`NSString.length`, `NSRange`), the same as Android.

## Files to create (all under `ios/PDFVoiceReader/` unless noted)

### 1. `Settings/VoiceSettings.swift`
- `enum SpeedRange`: `min 0.5`, `max 2.0`, `step 0.1`, `defaultValue 1.0`, `static func clamp(_ value: Float) -> Float` (clamp, then round to 1 decimal), same as Kotlin `SpeedRange`.
- `enum SpeechRate`: `static func utteranceRate(forMultiplier m: Float) -> Float` returns `AVSpeechUtteranceDefaultSpeechRate * SpeedRange.clamp(m)`, then clamped into `AVSpeechUtteranceMinimumSpeechRate...AVSpeechUtteranceMaximumSpeechRate`.
- `struct VoiceInfo: Equatable { let identifier: String; let name: String; let languageTag: String; let quality: Int }` (quality: 1 default, 2 enhanced, 3 premium).
- `struct VoiceOption: Equatable { let identifier: String; let label: String }`.
- `enum VoiceOptions { static func build(_ voices: [VoiceInfo], languageTag: String) -> [VoiceOption] }`: keep voices whose language (text before `-` or `_`) equals the language of `languageTag`; sort by quality descending, then name ascending; label is the voice name, plus ` (Enhanced)` for quality 2 or ` (Premium)` for quality 3.

### 2. `PDF/PdfTextExtractor.swift`
- `struct PdfPage: Equatable { let number: Int; let rawText: String }` (page numbers start at 1).
- `enum PdfTextExtractor { static func extractPages(url: URL, onTotal: (Int) -> Void, onPage: (PdfPage) -> Void) -> Error? }` is a synchronous function that the caller runs off the main thread. Open with `PDFDocument(url:)`, return an error (`NSError` with a short message) if it is nil. Call `onTotal(document.pageCount)` once, then for each page call `onPage(PdfPage(number: i + 1, rawText: page.string ?? ""))`. Stop early (return nil) if `Task.isCancelled`. Return nil on success.

### 3. `Speech/SpeechEngine.swift`
`final class SpeechEngine: NSObject, ObservableObject, AVSpeechSynthesizerDelegate`, a port of the Android `SpeechEngine` behaviour:
- `@Published private(set) var ready: Bool` (true after init), `currentIndex: Int`, `playing: Bool`, `ended: Bool`, `rate: Float` (starts at `SpeedRange.defaultValue`), `voiceIdentifier: String?`.
- `func load(_ chunks: [Chunk])` stops speech and resets index to 0, ended false, resume offset 0.
- `func append(_ newChunks: [Chunk])`: adds chunks; if the engine was waiting for more text (reached the end of the loaded chunks while loading continues), start speaking the first new chunk.
- `func setLoading(_ value: Bool)`: when loading ends while waiting, set `playing = false`, `ended = true`.
- `func play(fromIndex: Int? = nil)`: speak from the given chunk (or the current one); resume from the saved word offset when it is the current chunk; if `ended`, start from chunk 0. Do nothing if there are no chunks.
- `func pause()`: remember the latest spoken word offset as the resume offset, then `stopSpeaking(at: .immediate)` and set `playing = false`. Pause is a stop plus remembered offset, not `pauseSpeaking`.
- `func skip(toIndex index: Int)`: stop and speak from that chunk start (used by page buttons).
- `func setRate(_ multiplier: Float)`: clamp with `SpeedRange.clamp`, store in `rate`, and if playing, restart from the current word offset so the new speed applies.
- `func voices() -> [VoiceInfo]`: from `AVSpeechSynthesisVoice.speechVoices()` (map `.quality` to 1/2/3, `.language` to `languageTag`).
- `func setVoice(_ identifier: String)`: store, and restart from the current word offset if playing.
- `func currentOffset() -> Int`.
- Speaking: for chunk `i` and offset `o`, speak `(text as NSString).substring(from: o)` in an `AVSpeechUtterance` with `rate = SpeechRate.utteranceRate(forMultiplier: rate)`, and `voice` from `voiceIdentifier` (`AVSpeechSynthesisVoice(identifier:)`) or the voice for `Locale.current.identifier` language when none is chosen. Keep `spokenBase = o`.
- `speechSynthesizer(_:willSpeakRangeOfSpeechString:utterance:)`: `latestWordOffset = spokenBase + characterRange.location` (only for the current utterance).
- `didStart`: set `currentIndex` and `playing = true`.
- `didFinish`: if the finished utterance is the current one, reset resume offset to 0 and speak the next chunk, or wait (if loading) or set `ended = true, playing = false`.
- `didCancel`: do nothing (stops are intentional). Identify the current utterance by keeping a reference `currentUtterance` and comparing with `===`, so cancelled utterances never advance playback.
- Before the first speak, configure the audio session: `AVAudioSession.sharedInstance().setCategory(.playback, mode: .spokenAudio)` then `setActive(true)`, inside `do/catch` that ignores errors.

### 4. `ViewModel/ReaderViewModel.swift`
`@MainActor final class ReaderViewModel: ObservableObject` owning one `SpeechEngine` (create it in `init`, forward its `objectWillChange` so views update: `engine.objectWillChange.sink { [weak self] _ in self?.objectWillChange.send() }` with a stored `Set<AnyCancellable>`; `import Combine`).
- `@Published` properties: `title: String`, `totalPages: Int`, `loadedPages: Int`, `loading: Bool`, `errorMessage: String?`, `chunks: [Chunk]`.
- `func open(url: URL)`: cancel any previous load; call `url.startAccessingSecurityScopedResource()` and stop accessing when extraction ends; set `title` to the file name without extension; reset state; `engine.load([])`; run extraction in a `Task.detached`. For each page: `TextCleaner.clean`, then `SentenceChunker.chunk(text, page: number, startIndex: <current chunk count>)`, then on the main actor append to `chunks`, call `engine.append`. After the first page that produced chunks, call `engine.play(fromIndex: 0)` once (start after first page, like Android task 005). When extraction finishes call `engine.setLoading(false)`; set `errorMessage` if extraction returned an error or the document has no text at all ("No readable text found. Scanned PDFs are not supported yet.").
- `func togglePlay()`, `func nextPage()`, `func previousPage()` using `PageNavigator` on `chunks` and `engine.currentIndex`, then `engine.skip(toIndex:)`.
- `var currentPage: Int` (page of the current chunk, 0 when no chunks), `var currentText: String` (current chunk text, empty if none).
- `func setRate(_:)`, `func voiceOptions() -> [VoiceOption]` (using `VoiceOptions.build(engine.voices(), languageTag: Locale.current.identifier)`), `func setVoice(_ identifier: String)`.

### 5. `Views/PlayerView.swift` and replace `ContentView.swift`
- `ContentView` creates `@StateObject private var model = ReaderViewModel()` and shows `PlayerView(model: model)`.
- `PlayerView` (driving friendly, large controls):
  - Top: file title (or "PDF Voice Reader" when none), `Page X of Y` while a document is open, a `ProgressView` while loading.
  - Middle: scrollable current sentence text in a large font, or an empty-state message "Open a PDF to start listening".
  - Big buttons: `Open PDF`, `Previous page`, a very large Play/Pause button (SF Symbols `play.fill` / `pause.fill`), `Next page`.
  - Speed row: a `Slider` bound to rate from 0.5 to 2.0 step 0.1 with the label `Speed 1.0x`; call `model.setRate` on change.
  - Voice: a `Menu` listing `model.voiceOptions()`; selecting calls `model.setVoice`.
  - Error message in red when `errorMessage` is not nil.
  - Open PDF uses `.fileImporter(isPresented:allowedContentTypes: [.pdf], allowsMultipleSelection: false)` (`import UniformTypeIdentifiers`); on success call `model.open(url:)`.
  - Add `.accessibilityLabel` to the icon-only buttons.

## Tests to add (folder `ios/PDFVoiceReaderTests/`, `import XCTest`, `@testable import PDFVoiceReader`)
- `VoiceSettingsTests.swift`: `SpeedRange.clamp` (below min gives 0.5, above max gives 2.0, 1.04 gives 1.0, 1.06 gives 1.1); `SpeechRate.utteranceRate` (multiplier 1.0 equals `AVSpeechUtteranceDefaultSpeechRate`, 2.0 and 0.5 stay inside the min/max constants, 0.5 is lower than 1.0); `VoiceOptions.build` (filters other languages, sorts premium before enhanced before default, then by name, labels include `(Enhanced)` / `(Premium)` only for those qualities).
- `PdfTextExtractorTests.swift`: create a 2 page PDF in the test with `UIGraphicsPDFRenderer` (draw "Hello page one" and "Hello page two" with `NSString.draw(at:withAttributes:)`), write it to a temp file URL, call `PdfTextExtractor.extractPages`, and assert total pages is 2, the pages arrive as numbers 1 and 2, and each `rawText` contains its own phrase. Add a second test: a URL to a missing file returns a non-nil error.

## Acceptance checks
Cannot be run here. The owner pushes and the cloud build must show: the app builds, all old and new tests pass. In the result file list every created or changed file and which Android behaviour each part ports. Mention any API you were unsure about.

Mark the status `DONE_UNVERIFIED`. Write `results/102-result.md` using `tasks/TEMPLATE.md`.
