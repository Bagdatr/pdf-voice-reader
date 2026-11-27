# Architecture decisions

Owner: Claude (architect). Codex must not change this file.

| # | Decision | Status |
| --- | --- | --- |
| 1 | Kotlin, Jetpack Compose, Material 3, MVVM, Hilt (Hilt added in a later task) | Fixed |
| 2 | minSdk 26 | Fixed |
| 3 | applicationId and package root: `com.pdfvoicereader.app` | Provisional; confirm before the first APK is shared, because it cannot change once builds are installed |
| 4 | Speech: Android TextToSpeech, offline-capable voice required | Fixed |
| 5 | PDF text extraction: PdfBox-Android (compatibility check pending) | Provisional |
| 6 | Background playback: Media3 MediaSessionService with a custom Player wrapping TextToSpeech | Fixed, built in phase 2 |
| 7 | Saved position = document id + page + sentence + character offset in the sentence; resume from the last spoken word when the speech engine reports word positions, otherwise from the start of the sentence | Fixed (amended after owner test) |
| 8 | Front matter (copyright page, printing numbers) is not auto-skipped, because skipping can delete real content; the user navigates by page instead | Fixed |

Full plan: `docs/plan.md`.

## Notes
- Task 001 build was not verified by Codex (its sandbox ended the Gradle run). The architect reviewed the code and added the `<queries>` entry for the text-to-speech service to the manifest, which Android 11+ needs. Build is verified on the owner's machine.
- Android Gradle Plugin lowered from 8.2.1 to 8.1.2 because the owner's Android Studio supports AGP 8.1.2 at most. Upgrade AGP together with Android Studio later.
- Task 001 verified on the owner's phone (Samsung SM-S908B): app installs, voice ready, offline voice yes, test sentence is spoken.
- Builds are verified by the owner in Android Studio, not by Codex.

- 9: Library is stored as a small JSON file in app storage (no Room yet, no new libraries); can move to Room later if it grows. Opening a PDF again resumes at the saved sentence and word offset but does not start playing by itself.

## iOS version (started 2026-11-09)

Owner has Windows only: no Mac, no iPhone. iOS code is written by Codex on Windows and compiled and unit tested only by a cloud macOS build (GitHub Actions, workflow `.github/workflows/ios.yml`). It cannot be run on a device until the owner has an iPhone, so all iOS tasks end `DONE_UNVERIFIED` until the cloud build is green.

| # | Decision |
| --- | --- |
| 101 | Code lives in `ios/` in this same project. Native Swift and SwiftUI, minimum iOS 16. |
| 102 | The Xcode project is generated from `ios/project.yml` with XcodeGen on the macOS runner. Do not create or commit an `.xcodeproj`. |
| 103 | Bundle id `com.pdfvoicereader.app` (provisional, same as Android). Product name `PDFVoiceReader`. |
| 104 | PDF text: PDFKit (`PDFDocument`, `PDFPage.string`), page by page on a background task. No third-party libraries. |
| 105 | Speech: `AVSpeechSynthesizer`, one chunk at a time chained in `didFinish`; word position from `willSpeakRangeOfSpeechString` (same resume idea as Android: restart the sentence from the last spoken word). |
| 106 | Text pipeline is a line-by-line port of the Android Kotlin code (`TextCleaner`, `SentenceChunker`, `PageNavigator`, `Chunk`), with the Android unit tests ported to XCTest and the same expected values. |
| 107 | Background audio: `AVAudioSession` category `.playback`, mode `.spokenAudio`, `UIBackgroundModes` = `audio`, lock screen via `MPNowPlayingInfoCenter` and `MPRemoteCommandCenter`. |
| 108 | Library: JSON file in Application Support; picked files are copied into the app folder (no security-scoped bookmarks). Same data as Android (`LibraryEntry`). |
