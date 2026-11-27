# Task 009: Two screens (Library and Player), big buttons, dark theme

## Why
The app is used while driving: big controls, a big readable sentence, no clutter. Right now everything sits on one crowded screen, the sentence box is small, and there is no way back to the Recent files list without closing the app. Look and layout only; no logic changes.

## Files and style
Mainly `MainActivity.kt` (split into small composables in new files under `com.pdfvoicereader.app.ui` if it gets long: `LibraryScreen.kt`, `PlayerScreen.kt`, `Theme.kt`). One statement per line, one-line comments only. No new dependencies. Do not change `MainViewModel`, the engine, the service or the library code (a tiny read-only helper in the UI is fine).

## Requirements

### 1. Theme (`Theme.kt`)
`PdfReaderTheme` composable: use `darkColorScheme()` when `isSystemInDarkTheme()` is true, otherwise `lightColorScheme()`, wrapped in `MaterialTheme`. Use it instead of the plain `MaterialTheme` in `setContent`. Set the window background by wrapping the content in `Surface(color = MaterialTheme.colorScheme.background)`.

### 2. Screen switching
In `MainActivity` keep `var showLibrary by remember { mutableStateOf(true) }` (no navigation library). Show the Library screen when `showLibrary` is true, otherwise the Player screen.
- When the user picks a PDF or taps a Recent entry, set `showLibrary = false`.
- If `state.chunks` is not empty when the app opens (the app re-attached to the playing document), start with `showLibrary = false`. Use `remember(state.chunks.isNotEmpty())` carefully so the first non-empty state switches to the player only once at start, not every time.
- Add `BackHandler(enabled = !showLibrary) { showLibrary = true }` (`androidx.activity.compose.BackHandler`) so Back from the Player goes to the Library without stopping speech.

### 3. Library screen (`LibraryScreen.kt`)
Column with 16dp padding:
1. Title `PDF Voice Reader` (headlineMedium).
2. Row: `Choose PDF` button and `Voice settings` button (same behaviour as now, same dialog).
3. If a document is loaded (`state.chunks.isNotEmpty()`), a card `Now playing` with the file name and `Page X of Y`; tapping it sets `showLibrary = false`.
4. Heading `Recent files` and a `LazyColumn` of cards (full width, min height 72dp, 12dp spacing): file name (max 2 lines, ellipsis), `Page X of Y` in small text, and a `LinearProgressIndicator` with progress `page / totalPages` (0 if totalPages is 0). Tapping a card calls `vm.openFromLibrary(entry)` and sets `showLibrary = false`.
5. If there are no recent files, show the text `No files yet. Tap Choose PDF.`
6. At the bottom, small text: `Voice ready` or `Voice not available` (as today). Remove the `Offline voice` line.

### 4. Player screen (`PlayerScreen.kt`)
Column, 16dp padding, top to bottom:
1. Row: `Library` button (sets `showLibrary = true`) and `Voice` button (opens the voice settings dialog).
2. File name, one line with ellipsis (bodyMedium), and `Page X of Y` (titleMedium). While loading or on error also show the status text; when ready hide the status text.
3. The current sentence in a box that takes all remaining vertical space (`Modifier.weight(1f)`), vertically scrollable, text size 26sp with line height 36sp, high contrast.
4. A `LinearProgressIndicator` for `(currentIndex + 1) / chunks.size` and below it small text `Sentence N of M`.
5. The main control row, buttons at least 72dp high: `Previous` (weight 1), `Play` or `Pause` (weight 2, 96dp high, text 24sp), `Next` (weight 1). Same behaviours as now, including requesting the notification permission on first Play.
6. Row: `Prev page` and `Next page`, 56dp high, equal weight.
7. Row: the `Page` number field (weight 1, numeric keyboard: `KeyboardOptions(keyboardType = KeyboardType.Number)`) and a `Go` button.
8. Small text at the very bottom (bodySmall): `Extraction N ms · P pages · C characters`.

### 5. Voice settings dialog
Keep the existing dialog and its behaviour; just move it so both screens can open it (state `showVoiceSettings` lives in `MainActivity`). Make the voice list scroll inside a fixed height box (`Modifier.heightIn(max = 320.dp)`) so the Preview and Close buttons stay visible.

### 6. Do not change
Any ViewModel, engine, service, library storage or extraction code.

## Acceptance checks (owner tests on the phone)
1. App opens on the Library screen with Recent files as cards with progress bars.
2. Tapping a file opens the Player; the sentence area is large and fills the screen; Play/Pause is the biggest button.
3. Back or the `Library` button returns to the Library without stopping speech; `Now playing` card returns to the Player.
4. Swiping the app away and reopening while it plays opens straight on the Player.
5. Dark theme follows the phone setting.
6. `./gradlew test` and `./gradlew assembleDebug` pass (if Gradle can't run, report DONE_UNVERIFIED per AGENTS.md).

Write `results/009-result.md` using `tasks/TEMPLATE.md`.
