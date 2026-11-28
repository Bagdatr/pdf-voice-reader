# Task 103 (iOS): Lock screen controls, interruptions, sleep timer

## Why
Task 102 gave the iOS app a working reader. This task makes it safe for driving: reading continues with the screen locked (the `audio` background mode is already in `ios/project.yml` and the audio session is already `.playback`), phone calls and headphone unplugging pause it, the lock screen and Control Center show controls, and a sleep timer exists. Library, saved position and open-in come in task 104, so do not add them.

## Read first
`AGENTS.md` (iOS rules), `DECISIONS.md`, the current iOS files in `ios/PDFVoiceReader/` (`Speech/SpeechEngine.swift`, `ViewModel/ReaderViewModel.swift`, `Views/PlayerView.swift`; they were reviewed and rewritten by the architect, keep their structure and style), and the Android versions: `timer/SleepTimer.kt`, `timer/SleepTimerLabel.kt`, `ui/SleepTimerDialog.kt`, `speech/AudioFocusHelper.kt`, `speech/PlaybackService.kt` (behaviour only), and test `app/src/test/java/com/pdfvoicereader/app/timer/SleepTimerLabelTest.kt`.

## Rules
- iOS 16 APIs only, Swift 5 language mode, Apple frameworks only (AVFoundation, MediaPlayer, Combine, SwiftUI).
- One statement per line, one-line comments only, no semicolons joining statements.
- Do not edit `ios/project.yml`, the workflow, or the text/PDF/Settings files. Keep changes to `SpeechEngine.swift` small; if you need a new engine method, add it and mention it in the result.
- All state changes on the main thread (use `DispatchQueue.main.async` in notification callbacks that may arrive elsewhere).

## Files to create or change (under `ios/PDFVoiceReader/`)

### 1. `Speech/AudioSessionObserver.swift`
`final class AudioSessionObserver` created with `init(engine: SpeechEngine)`. It observes with `NotificationCenter` (remove observers in `deinit`):
- `AVAudioSession.interruptionNotification`: on `.began`, if `engine.playing` then remember `resumeAfterInterruption = true` and call `engine.pause()`. On `.ended`, if `resumeAfterInterruption` is true and the userInfo options contain `.shouldResume`, call `engine.play()`; always reset the flag.
- `AVAudioSession.routeChangeNotification`: if the reason is `.oldDeviceUnavailable` (headphones or Bluetooth disconnected) and `engine.playing`, call `engine.pause()` and do not auto resume.
Same behaviour as Android audio focus loss and "becoming noisy".

### 2. `Speech/NowPlayingController.swift`
`final class NowPlayingController` created with `init(engine: SpeechEngine, onNextPage: @escaping () -> Void, onPreviousPage: @escaping () -> Void)`.
- Registers `MPRemoteCommandCenter.shared()` commands: `playCommand` calls `engine.play()` (only if not playing), `pauseCommand` calls `engine.pause()`, `togglePlayPauseCommand` toggles, `nextTrackCommand` calls `onNextPage`, `previousTrackCommand` calls `onPreviousPage`. Each handler returns `.success`. Remove targets in `deinit`.
- `func update(title: String, page: Int, totalPages: Int, playing: Bool)` sets `MPNowPlayingInfoCenter.default().nowPlayingInfo` with `MPMediaItemPropertyTitle` (the title, or "PDF Voice Reader" when empty), `MPMediaItemPropertyArtist` (`"Page X of Y"`), and `MPNowPlayingInfoPropertyPlaybackRate` (1.0 when playing, 0.0 when not). When there is no document (`totalPages == 0`) set `nowPlayingInfo = nil`.

### 3. `Timer/SleepTimerLabel.swift` and `Timer/SleepTimer.swift`
Port `SleepTimerLabel.kt` and `SleepTimer.kt` with the same behaviour and same option list (read `SleepTimerDialog.kt` for the options and wording).
- `SleepTimerLabel`: the pure remaining-time text function, identical output to Kotlin for the same inputs.
- `SleepTimer`: `final class SleepTimer: ObservableObject` with `@Published private(set) var remainingSeconds: Int?` (nil when off), `func start(minutes: Int, onExpired: @escaping () -> Void)`, `func cancel()`. Use a repeating `Timer.scheduledTimer` (1 second) on the main run loop and count down using the end `Date` (so it stays correct after the app was in the background); invalidate on cancel and on expiry; call `onExpired` once at the end.

### 4. `ViewModel/ReaderViewModel.swift` (extend, do not rewrite)
- Own an `AudioSessionObserver`, a `NowPlayingController` and a `SleepTimer` (forward the timer's `objectWillChange` like the engine's).
- Build the `NowPlayingController` with `onNextPage: { [weak self] in self?.nextPage() }` and the previous equivalent. Because those need `self`, create it in `init` after all stored properties are set (make it an implicitly unwrapped optional `private var nowPlaying: NowPlayingController?`).
- Call `nowPlaying?.update(...)` whenever `engine.playing`, `engine.currentIndex`, `title` or `totalPages` change: do this inside the existing `engine.objectWillChange` sink using `DispatchQueue.main.async` (the published values are updated after `willChange`), and also at the end of `open(url:)`.
- `func startSleepTimer(minutes: Int)`: `sleepTimer.start(minutes:) { [weak self] in self?.engine.pause() }`. `func cancelSleepTimer()`.
- `var sleepTimerText: String?`: label from `SleepTimerLabel` when running, else nil.

### 5. `Views/PlayerView.swift` (extend)
Add a `Menu` (same style as the Voice menu, icon `moon.zzz`) listing the sleep timer options plus an "Off" item (only shown while running), and show the remaining time text next to it while running. Keep all existing controls.

## Tests (folder `ios/PDFVoiceReaderTests/`)
- `SleepTimerLabelTests.swift`: port every test from `SleepTimerLabelTest.kt`, same inputs and expected strings.
- `SleepTimerTests.swift`: `start(minutes: 1)` sets `remainingSeconds` to a value between 59 and 60 inclusive; `cancel()` sets it to nil.

## Acceptance checks
Cannot be run here. The owner pushes and the cloud build must show: the app builds and all old and new tests pass. In the result file list every file created or changed and which Android behaviour each part ports, and mention any API you were unsure about.

Mark the status `DONE_UNVERIFIED`. Write `results/103-result.md` using `tasks/TEMPLATE.md`.
