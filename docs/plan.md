# Android PDF Voice Reader – Build Plan

Date: 2026-10-28 (revised)

## Vision and goals

Build a small Android app that opens any text-based PDF and reads it aloud with a natural voice, so people can "read" documents while driving, walking, cooking or exercising. The app does one job well: pick a PDF, press play, keep listening.

- **Primary user:** someone with reports, contracts, articles or study material who has no time to sit and read, especially during a commute.
- **Core promise:** two taps from opening the app to hearing the document, and playback that keeps going with the screen off.
- **Driving rule:** everything important is reachable without looking at the phone (lock-screen controls, headset or steering-wheel buttons, voice assistant commands).
- **Success measures for v1:** on a named test phone with a 50-page sample PDF, speech starts within 5 seconds once the voice is initialized (measure first, then adjust the target); playback survives a locked screen and a phone call; and the app resumes at the start of the interrupted sentence after being closed.

## MVP scope

The first release covers eight features and nothing else. Anything not listed waits for a later version.

| Feature | In MVP | Notes |
| --- | --- | --- |
| Upload a PDF | Yes | System file picker plus "Share to app" from email, WhatsApp, Drive |
| Extract text | Yes | Text-based PDFs only, checked against your own sample PDFs; scanned PDFs come in phase 5 |
| Read aloud | Yes | Built-in Android text-to-speech with an offline-capable voice; must pass an airplane-mode test |
| Play / pause / skip sentence / skip page | Yes | Big buttons, also on lock screen and headset |
| Speed and voice choice | Yes | 0.5x to 2.0x, pick from installed voices |
| Resume where you stopped | Yes | Page and sentence saved per file; resumes from the start of the interrupted sentence |
| Simple library | Yes | List of recent PDFs with progress bar |
| Sleep timer | Yes | 15 / 30 / 60 minutes |
| Accounts, cloud sync, ads | No | Keeps the app private and simple |
| Editing or annotating PDFs | No | Not a PDF editor |
| Other formats (EPUB, DOCX) | Later | Same pipeline, new extractors |

## Technology choices

Kotlin with Jetpack Compose gives the fastest route to a clean, accessible UI. Library versions change often, so confirm current versions before starting.

| Area | Choice | Why |
| --- | --- | --- |
| Language and UI | Kotlin, Jetpack Compose, Material 3 | Current Android standard, less boilerplate |
| Architecture | MVVM, Hilt for dependency injection | Simple, testable, well documented |
| PDF text extraction | PdfBox-Android (Apache 2.0 licence), subject to a dependency and compatibility check | Works on older Android versions. Android's PdfRenderer can extract text only from API 35 (Android 15), so it cannot be the only path to Android 8 |
| Scanned PDFs (phase 5) | PdfRenderer to bitmap, then ML Kit on-device text recognition | Offline OCR, no server needed |
| Speech engine (MVP) | Android TextToSpeech with the Google engine | Free, offline, many languages and voices |
| Speech engine (v2, optional) | On-device neural voices (for example Piper through sherpa-onnx) or a cloud voice API | Higher quality; costs size or money |
| Background playback | Media3 MediaSessionService in a foreground service, with a custom Player that wraps TextToSpeech | Lock screen, Bluetooth and car buttons work only once the speech engine is wrapped as a player; this needs an early spike |
| Storage | Room database, DataStore for settings | Library, saved position, preferences |
| Minimum Android version | Android 8.0 (API 26) | Covers nearly all active phones |

Avoid iText and MuPDF for a closed-source app: both are AGPL-licensed.

Do not promise to read "any text-based PDF" yet. Reading order for columns, tables and line breaks varies a lot, so extraction quality must be validated on your own PDFs first.

## Architecture

```mermaid
flowchart LR
    A[Pick a PDF<br/>File picker or Share to app] --> B[Extract text<br/>PdfBox-Android, OCR if scanned]
    B --> C[Clean and split<br/>Remove headers, sentence chunks]
    C --> D[Speak<br/>Android TTS, chunk by chunk]
    U[Controls<br/>Screen, lock screen, headset, car buttons] -->|play, pause, skip| P
    P[Player service<br/>Media3 session with custom TTS player, foreground service<br/>Audio focus, sleep timer, saved position] --> C
    P --> D
    P -->|saves position| DB[(Local database - Room<br/>Library, saved position, settings)]
```

The PDF becomes speech through a one-way pipeline. One player service sits underneath it, takes commands from every control and saves the position. The code splits into four packages:

- **data:** Room database, PDF extractor, settings storage
- **domain:** text cleaner, sentence chunker, playback queue
- **service:** player service and the speech engine wrapper
- **ui:** Library and Player screens in Compose

## Voice engine design

The voice engine turns extracted text into short sentences and speaks them one at a time, so the app always knows where it is.

1. **Clean the text.** Remove page numbers and clearly repeated headers and footers, and fix words split by a hyphen at a line end. Keep this conservative: a filter that deletes real content is worse than a header read twice. Join broken lines into paragraphs.
2. **Split into chunks.** Cut at sentence ends, about 200 to 500 characters each. Android limits a single speech request (see `getMaxSpeechInputLength`, usually 4,000 characters), so never send a whole page at once.
3. **Queue and track.** Give each chunk an ID and listen to the engine's progress callbacks to know which sentence is being spoken.
4. **Save a stable position.** Store the document identity, page and sentence position, not just a chunk number, because chunk numbers can shift when the cleaning rules change. Write it every few seconds and on pause.
5. **Define pause and resume.** Android's stop call interrupts speech and clears the queue, so resume is built by the app. MVP rule: resume from the beginning of the interrupted sentence by queuing again from there.
6. **Pick an offline voice.** Some installed voices need a network connection. Prefer an offline-capable voice, explain how to download a missing one, and verify in airplane mode.
7. **Handle interruptions.** Pause on phone calls and on other apps that take audio focus; lower volume briefly for short navigation prompts; resume when focus returns.
8. **Expose one player.** A custom Media3 Player implementation (for example built on SimpleBasePlayer) wraps the speech engine, so the screen, notification, headset buttons and voice assistant all control the same thing. A media session alone does not connect those controls to speech.

**Voice quality path.** Start with the built-in engine so the app works offline and costs nothing. Judge voice quality by listening early, on your phone. Add a downloadable high-quality voice later, and offer a cloud voice only as an optional extra, since a car often loses signal.

## Driving-friendly UX and safety

The app must be usable without looking at it. Two screens are enough: Library and Player.

- **Player screen:** one huge play/pause button, large "back 30 seconds" and "forward 30 seconds" or "previous / next sentence" buttons, current sentence in large type, speed control. High contrast, dark theme by default.
- **Hands-free control:** the media session lets Bluetooth headsets, steering-wheel buttons and Google Assistant commands ("pause", "next") control playback with no extra code.
- **Lock screen and notification:** full controls and the document title, so the phone can stay in a pocket or mount.
- **Keep playing:** foreground service, partial wake lock only while speaking, and a request to be excluded from battery optimisation if playback stops early.
- **Auto-resume:** reopening the app or pressing a headset button continues from the saved sentence.
- **Safety:** the app never asks for input during playback, shows no pop-ups, and reminds the driver once at first launch to set up the document before driving. Android Auto support is a possible later step and has its own review rules.

## Build roadmap

The first useful test is much smaller than the full release, so the plan has three goals: a first APK on your phone, an MVP candidate, then the Play Store release. Phases 0 to 4 produce the MVP candidate in about 4 to 6 weeks of part-time solo work. Phases 5 and 6 follow after your first successful trial and add about 3 to 4 weeks. These are rough estimates; revise them after phase 1.

| Phase | Work | Done when | Estimate |
| --- | --- | --- | --- |
| 0. Setup | Android Studio project, Compose, Hilt, Room, Git repository, app name and icon | Empty app builds and runs on a real phone | 2 to 3 days |
| 1. First APK | File picker, PdfBox text extraction, text cleaning, chunking, Android TTS with an offline-capable voice, play/pause | **First APK:** one of your own PDFs is read aloud on your own phone; startup time and voice quality are noted | 1 week |
| 2. Reliable listening | Early spike first: custom Player wrapping TextToSpeech, Media3 session, foreground service, notification and lock-screen controls, audio focus, resume from the start of the interrupted sentence, speed and voice settings | Reading continues with the screen locked, survives a phone call, and pause and resume behave correctly | 1 to 2 weeks |
| 3. Library and resume | Room database, recent files list, saved page and sentence position, progress bar, share-to-app intent, sleep timer | Closing and reopening continues at the same place | 1 week |
| 4. Driving polish and verification | Large-button player, dark theme, headset and steering-wheel testing, battery tuning, accessibility labels, automated tests | **MVP candidate:** tests pass and a device-test report records what was checked | 1 week |
| 5. Scanned PDFs | Detect pages with no text, render page to image, on-device OCR, cache results | Scanned document is read aloud, slower the first time | 1 to 2 weeks |
| 6. Test and release | Device testing, crash reporting, privacy policy, store listing, closed test, production release | App live on Google Play | 2 weeks |

**With every test APK**, provide the version number, a list of changes, known issues, test results and short install steps. Keep the same app ID and signing key, raise the version number each time, and use tested database migrations so your library and progress survive updates.

## Edge cases and risks

| Risk | What happens | Plan |
| --- | --- | --- |
| Scanned or image-only PDF | No text found, silence | Detect empty pages, show a clear message in MVP, add OCR in phase 5 |
| Multi-column layouts, tables, footnotes | Text read in the wrong order | Test on your own PDFs in phase 1, sort text by position, keep header and footer removal conservative, accept imperfect tables |
| Very large PDFs (500+ pages) | Slow start, high memory use | Extract and clean page by page in the background, start speaking after page 1 |
| App killed in the background | Reading stops | Foreground service, battery-optimisation prompt, saved position for instant resume |
| Missing or robotic voice | Poor first impression | Check installed voices at first launch, guide the user to download a better voice |
| Unsupported language | Wrong pronunciation | Detect the language, pick a matching voice, allow manual override |
| Password-protected PDF | Extraction fails | Show a clear message; support password entry later |
| Voice needs a network connection | Silence in airplane mode or a tunnel | Select an offline-capable voice, explain missing downloads, test in airplane mode |
| Phone call or navigation prompt | Overlapping audio | Respect audio focus: pause for calls, duck for short prompts |
| Driver distraction | Safety and store-policy concern | No interaction needed during playback; keep UI minimal and state the safe-use note |

## Testing, release and costs

**Testing**

- Unit tests for text cleaning and chunking (the part most likely to have bugs).
- Real-device tests on at least three phones of different brands and Android versions, since background limits differ by manufacturer.
- Scenario tests: lock screen, phone call, Bluetooth headset, car Bluetooth, low battery mode, airplane mode.
- A test set of PDFs: start with a few of your own, then add plain text, two columns, tables, scanned, 500 pages, non-English, password-protected.
- Offline test: airplane mode with the chosen voice.
- Measurements: startup time and memory use on the test phone, recorded against the targets.

**Release**

- Test privately first: install the APK directly on your phone before any Play Store step. The install method depends on your phone and on Google's current developer verification rules, so check this before the first APK. Use the same app ID and signing key for every build, so updates install over the previous version.
- Register a Google Play developer account (one-time fee, currently about $25 USD).
- New personal accounts may need a closed test with a minimum number of testers for a set period before production. Check Google's current rule early so it does not delay launch.
- Prepare a privacy policy. The simplest honest claim: files stay on the device, no account, no data collected. This only holds while the app uses on-device speech.
- Store listing: screenshots of the player, a short video, and a plain description of the driving use.

**Costs**

- MVP: free to run. Built-in speech and on-device OCR have no per-use cost.
- Optional cloud voices later: billed per character, so a subscription or a usage limit would be needed.
- Open question: free app, one-time purchase or subscription? This only matters once cloud voices are added.

## Future features and next step

**Later versions**

- Higher-quality offline neural voices as a downloadable add-on.
- EPUB, Word, web page and plain-text support through the same pipeline.
- AI summary mode: "give me a 2-minute summary, then read the details" (needs an internet connection and a cost plan).
- Voice commands inside the app: "next page", "read the conclusion".
- Bookmarks, page jump and chapter list from the PDF outline.
- Android Auto media app support.
- Pronunciation dictionary for names and abbreviations.
- Translate and read in another language.

**Next step**

Work toward the first APK in this order:

1. Confirm your phone model, Android version and reading languages, and pick 3 to 5 representative PDFs.
2. Create the Android Studio project (Empty Activity, Kotlin, Compose) and speak a hard-coded sentence with Android TextToSpeech on your phone.
3. Add the PDF picker, text extraction and chunking so one of your PDFs is read aloud.

This proves speech and extraction on real hardware before the background playback work starts.
