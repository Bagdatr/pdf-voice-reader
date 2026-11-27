# Task 006: Background playback, lock screen controls, audio focus

## Why
The app must keep reading with the screen off or another app in front (driving use). It needs a notification and lock screen controls, headset or steering wheel button support, and it must pause for phone calls. This is DECISIONS.md item 6 (Media3 session with a custom Player wrapping the existing TTS engine).

## Dependencies to add (only these)
- `androidx.media3:media3-session:1.2.1`
- `androidx.media3:media3-common:1.2.1`

## Design (do exactly this, no other structure)
One process-wide holder owns the `SpeechEngine`, so the screen and the service use the same engine.

### 1. `ReaderHolder` (new file `speech/ReaderHolder.kt`)
1. `object ReaderHolder` with `fun engine(context: Context): SpeechEngine` that lazily creates one `SpeechEngine(context.applicationContext)` and returns it every time (synchronized).
2. `var title: String` (`@Volatile`, default `PDF Voice Reader`), set by the view model to the PDF file name.
3. `fun shutdown()` shuts the engine down and clears it.

### 2. MainViewModel
1. Replace `private val engine = SpeechEngine(app)` with `private val engine = ReaderHolder.engine(app)`.
2. In `choose(uri)` set `ReaderHolder.title` to the file name.
3. In `onCleared()` do NOT shut the engine down any more (the service may still use it). Remove the `engine.shutdown()` call.
4. `playPause()`: when the action starts playback, also call `PlaybackService.start(getApplication())` first (see below).

### 3. `speech/AudioFocusHelper.kt` (new)
1. Class `AudioFocusHelper(context: Context, onLoss: () -> Unit, onGain: () -> Unit)` using `AudioManager` and `AudioFocusRequest` (API 26, `AUDIOFOCUS_GAIN`, `USAGE_MEDIA`, `CONTENT_TYPE_SPEECH`, `setWillPauseWhenDucked(false)` not needed).
2. `fun request(): Boolean` and `fun abandon()`.
3. Listener: `AUDIOFOCUS_LOSS` and `AUDIOFOCUS_LOSS_TRANSIENT` call `onLoss`; `AUDIOFOCUS_GAIN` calls `onGain` only if loss was transient; `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK` does nothing (speech keeps going quietly by system ducking).

### 4. `speech/TtsPlayer.kt` (new): custom Media3 player
1. `class TtsPlayer(looper: Looper, private val engine: SpeechEngine, private val title: () -> String) : SimpleBasePlayer(looper)`.
2. `getState()` returns a `State` built from the engine state:
   - available commands: `COMMAND_PLAY_PAUSE`, `COMMAND_SEEK_TO_NEXT`, `COMMAND_SEEK_TO_PREVIOUS`, `COMMAND_GET_METADATA`, `COMMAND_GET_CURRENT_MEDIA_ITEM`;
   - `playWhenReady` = engine playing (reason `PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST`);
   - playback state `STATE_READY`, or `STATE_ENDED` when the engine state `ended` is true, or `STATE_IDLE` when not ready;
   - one `MediaItemData` with uid `doc`, `MediaMetadata` title from `title()` and `artist` `Sentence N of M` is NOT needed (title only), duration `C.TIME_UNSET`, `isSeekable = false`.
3. `handleSetPlayWhenReady(playWhenReady)`: if true call `engine.play()`, else `engine.pause()`; return `Futures.immediateVoidFuture()` (use `com.google.common.util.concurrent.Futures`, it comes with Media3).
4. `handleSeek(mediaItemIndex, positionMs, seekCommand)`: for `COMMAND_SEEK_TO_NEXT` or `COMMAND_SEEK_TO_NEXT_MEDIA_ITEM` call `engine.next()`, for the previous variants call `engine.previous()`. Return `Futures.immediateVoidFuture()`.
5. A public `fun refresh()` that calls `invalidateState()`. The service calls it whenever the engine state changes.
6. Because `engine.state` is a `StateFlow`, collect it in the service (below), not in the player.

### 5. `speech/PlaybackService.kt` (new): `MediaSessionService`
1. Companion `fun start(context: Context)` calls `ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))`.
2. `onCreate`: create the engine via `ReaderHolder.engine(this)`, the `TtsPlayer`, a `MediaSession.Builder(this, player).build()`, and a `PARTIAL_WAKE_LOCK` named `pdfvoicereader:playback` (not held yet).
3. `onGetSession` returns the session.
4. Collect `engine.state` in a `CoroutineScope(SupervisorJob() + Dispatchers.Main)`: on every change call `player.refresh()`; when `playing` becomes true acquire the wake lock (with a 4 hour timeout) and request audio focus; when it becomes false release the wake lock.
5. Audio focus: `onLoss` -> `engine.pause()` and remember `resumeAfterFocus = true` only for a transient loss; `onGain` -> `engine.play()` if `resumeAfterFocus`. A permanent loss clears the flag. A manual pause or play also clears the flag. Abandon focus when playback ended or the service is destroyed.
6. Stop the service when the user pauses for more than 10 minutes: when `playing` is false for 10 minutes (use a `delay` job that is cancelled when playing starts) call `stopSelf()`.
7. `onTaskRemoved`: do nothing special (keep playing).
8. `onDestroy`: release the session, player, wake lock, cancel the scope. Do not shut down the engine.

### 6. AndroidManifest.xml
1. Permissions: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, `WAKE_LOCK`.
2. Service: `<service android:name=".speech.PlaybackService" android:exported="true" android:foregroundServiceType="mediaPlayback">` with intent filter action `androidx.media3.session.MediaSessionService`.

### 7. MainActivity
1. On the first Play press on Android 13+ ask for `POST_NOTIFICATIONS` using `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`. Playback must start whether or not the user grants it (the notification just will not show).
2. No other UI change.

## Style
One statement per line, one-line comments only. Do not change behaviour of existing buttons.

## Acceptance checks (owner tests on the phone)
1. Press Play, lock the screen: reading continues.
2. A notification with the file name and play/pause/next/previous shows and works, also on the lock screen.
3. Switch to another app: reading continues.
4. A phone call or another audio app pauses it, and it resumes after a short interruption.
5. Bluetooth or wired headset play/pause button works.
6. `./gradlew assembleDebug` compiles (if Gradle cannot run, report DONE_UNVERIFIED per AGENTS.md).

Write `results/006-result.md` using `tasks/TEMPLATE.md`.
