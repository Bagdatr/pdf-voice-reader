# Task 101 (iOS): Scaffold and text pipeline port

## Why
First step of the iOS version (see the "iOS version" section in `DECISIONS.md` and the iOS rules in `AGENTS.md`). The owner has no Mac, so the code is compiled and tested only by the cloud build (`.github/workflows/ios.yml`). This task creates the app skeleton and ports the pure text logic from Android so the same tests pass on iOS.

## Already done by the architect (do not change)
- `ios/project.yml` (XcodeGen project: app target `PDFVoiceReader` from folder `ios/PDFVoiceReader`, test target `PDFVoiceReaderTests` from folder `ios/PDFVoiceReaderTests`, iOS 16, Info.plist is generated from `project.yml`, so do NOT create an `Info.plist`).
- `.github/workflows/ios.yml`.

## What to create (only these files)
Folder `ios/PDFVoiceReader/`:
1. `PDFVoiceReaderApp.swift`: `@main struct PDFVoiceReaderApp: App` showing `ContentView()` in a `WindowGroup`.
2. `ContentView.swift`: a simple SwiftUI view with the text `PDF Voice Reader` (title font) centred. Nothing else.
3. `Text/Chunk.swift`: `struct Chunk: Equatable { let page: Int; let indexInDocument: Int; let text: String }`.
4. `Text/TextCleaner.swift`: `enum TextCleaner { static func clean(_ raw: String) -> String }`, a line-by-line port of `app/src/main/java/com/pdfvoicereader/app/text/TextCleaner.kt`.
5. `Text/SentenceChunker.swift`: `enum SentenceChunker { static func chunk(_ text: String, page: Int, startIndex: Int) -> [Chunk] }`, a port of `.../text/SentenceChunker.kt` (same constants: target 150, merge limit 400, hard limit 600, paragraph aware, same behaviour).
6. `Text/PageNavigator.swift`: `enum PageNavigator` with `firstIndexOfPage(_:page:)`, `nextPageStart(_:currentIndex:)`, `previousPageStart(_:currentIndex:)` as in `.../text/PageNavigator.kt` (use argument labels `_ chunks:` first, then `page:` / `currentIndex:`).

Folder `ios/PDFVoiceReaderTests/` (each starts with `import XCTest` and `@testable import PDFVoiceReader`):
7. `TextCleanerTests.swift`, `SentenceChunkerTests.swift`, `PageNavigatorTests.swift`: ports of the Android tests in `app/src/test/java/com/pdfvoicereader/app/text/` with the same inputs and the same expected values, one XCTest method per Kotlin test.

## Porting rules
- Read the Kotlin files first. Behaviour must be identical, including edge cases, because both apps must split text the same way.
- Kotlin string length counts UTF-16 units. For every length threshold and index, use `(text as NSString).length` / `NSString` ranges (or `text.utf16.count`) so numbers match Kotlin. Do not use `String.count` for thresholds.
- Use simple APIs: `NSRegularExpression`, `components(separatedBy:)`, `trimmingCharacters(in:)`, `String.range(of:)`. Avoid Swift Regex literals (iOS 16 is fine but the toolchain risk is not worth it) and avoid anything newer than iOS 16.
- Keep the same function and constant names where possible (`target`, `mergeLimit`, `hardLimit`).
- One statement per line, one-line comments only.

## Acceptance checks
Cannot be run here. The owner pushes the files and the cloud build must show `xcodegen generate` succeeds, the app builds, and all tests in `PDFVoiceReaderTests` pass. List in the result file every file you created, and for each Kotlin test the name of the Swift test that ports it.

Mark the status `DONE_UNVERIFIED`. Write `results/101-result.md` using `tasks/TEMPLATE.md`.
