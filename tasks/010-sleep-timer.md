# Task 010: Sleep timer, and fix the Previous button text

## Why
MVP feature from the plan: a sleep timer (15 / 30 / 60 minutes) that pauses reading, also when the screen is off or the app screen is closed. Also on the phone the `Previous` button text wraps onto two lines ("Previ / ous") and `Next` is a different height.

## Files and style
One statement per line, one-line comments only. No new dependencies. Package `com.pdfvoicereader.app`.

## Requirements

### 1. Pure logic (`timer/SleepTimerLabel.kt`, no Android imports, unit tested)
1. `object SleepTimerLabel` with `fun remaining(ms: Long): String`:
   - `ms <= 0` returns `Off`;
   - less than 60000 returns `Less than 1 min left`;
   - otherwise whole minutes rounded up, e.g. 61000 returns `2 min left`, 60000 returns `1 min left`, 900000 returns `15 min left`.
2. `object SleepTimerOptions { val minutes = listOf(15, 30, 60) }`.

### 2. `timer/SleepTimer.kt` (process-wide, survives the screen closing)
1. `object SleepTimer` with its own `CoroutineScope(SupervisorJob() + Dispatchers.Main)`.
2. `val endsAt: StateFlow<Long?>` (epoch millis, null when off), backed by a private `MutableStateFlow`.
3. `fun start(minutes: Int, onExpire: () -> Unit)`: cancel any running timer, set `endsAt = now + minutes * 60000`, launch a job that waits until that time (`delay` in a loop with a 1000 ms step so a device sleep cannot skip far past the end; compare with `System.currentTimeMillis()`), then sets `endsAt = null` and calls `onExpire()`.
4. `fun cancel()`: cancel the job and set `endsAt = null`.

### 3. ViewModel (`MainViewModel`)
1. `val sleepEndsAt: StateFlow<Long?> = SleepTimer.endsAt`.
2. `fun setSleepTimer(minutes: Int?)`: `null` calls `SleepTimer.cancel()`; otherwise `SleepTimer.start(minutes) { engine.pause() }`. When the timer fires, also call `savePosition()` if the view model is still alive (launch it in `viewModelScope`; if the scope is cancelled nothing happens, that is fine).
3. Do not cancel the timer in `onCleared`.

### 4. UI
1. Player screen top row: three equal buttons `Library`, `Voice`, `Sleep`. `Sleep` opens a dialog.
2. New `ui/SleepTimerDialog.kt`: an `AlertDialog` titled `Sleep timer` listing `Off`, `15 minutes`, `30 minutes`, `60 minutes` as `RadioButton` rows (selected = the active choice; `Off` when no timer). Tapping a row calls `vm.setSleepTimer(...)` and closes the dialog. A `Close` button too.
3. Below the page line on the Player screen, when a timer is running show `Sleep timer: <SleepTimerLabel.remaining(left)>`. Update it once per second using a `LaunchedEffect` loop with `delay(1000)` that stores the current time in a `mutableStateOf`; stop the loop when no timer runs.
4. Fix the main control row in `PlayerScreen`: give all three buttons `Modifier.fillMaxSize()` after their weights (weights 1.2, 2 and 1.2), use `contentPadding = PaddingValues(horizontal = 4.dp)`, and for `Previous` and `Next` set text `maxLines = 1`, `softWrap = false` and `fontSize = 16.sp`.
5. Do not change the Library screen.

### 5. Tests
`SleepTimerLabelTest` in `src/test/.../timer/`: the cases in 1.1 and `SleepTimerOptions.minutes` equals 15, 30, 60.

## Acceptance checks (owner tests on the phone)
1. Player screen has Library / Voice / Sleep buttons; the Sleep dialog sets 15 / 30 / 60 minutes or Off; the countdown shows and updates.
2. With the timer set to 15 minutes (use the shortest for testing only; the owner may temporarily change `SleepTimerOptions.minutes` to include 1), reading pauses when it ends, even with the screen off.
3. `Previous`, `Play`, `Next` fit on one line each, same height.
4. `./gradlew test` and `./gradlew assembleDebug` pass (if Gradle can't run, report DONE_UNVERIFIED per AGENTS.md).

Write `results/010-result.md` using `tasks/TEMPLATE.md`.
