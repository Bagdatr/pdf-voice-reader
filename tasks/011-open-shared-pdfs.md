# Task 011: Open PDFs shared or opened from other apps

## Why
MVP feature from the plan: "Share to app". The owner gets PDFs in WhatsApp, Telegram, email and Files and wants to tap Share (or Open with) and choose PDF Voice Reader.

## Files and style
`AndroidManifest.xml`, `MainActivity.kt`, and one new file `ui/SharedPdf.kt`. One statement per line, one-line comments only. No new dependencies. Do not change `MainViewModel`, the engine, the service or the library code.

## Requirements

### 1. Manifest
In the `MainActivity` element:
1. Add `android:launchMode="singleTop"`.
2. Add two new `intent-filter` blocks (keep the existing launcher filter as is):
   - action `android.intent.action.VIEW`, categories `android.intent.category.DEFAULT` and `android.intent.category.BROWSABLE`, data `android:mimeType="application/pdf"`;
   - action `android.intent.action.SEND`, category `android.intent.category.DEFAULT`, data `android:mimeType="application/pdf"`.

### 2. `ui/SharedPdf.kt` (Android helper)
1. `object SharedPdf` with `fun uriFrom(intent: Intent?): Uri?`: returns `intent.data` for `ACTION_VIEW`, and for `ACTION_SEND` returns the stream extra (`intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)` on API 33+, the deprecated form below that, with `@Suppress("DEPRECATION")`). Returns null for anything else.
2. `suspend fun copyToAppStorage(context: Context, uri: Uri): Uri?`: the shared link only works for a short time, so copy the file into the app. Work on `Dispatchers.IO`. Read the display name with `contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)`; fall back to `shared.pdf`. Replace characters other than letters, digits, dot, dash and underscore in the name with `_`; make sure the name ends with `.pdf`. Copy the stream into `File(context.filesDir, "shared/<name>")` (create the folder; overwrite an existing file with the same name). Return `Uri.fromFile(file)`; return null if opening or copying fails (catch the exception).

### 3. MainActivity
1. In `onCreate`, after `setContent`, call `handleIntent(intent)`; also override `onNewIntent(intent)`: call `super`, `setIntent(intent)` and `handleIntent(intent)`.
2. `handleIntent(intent: Intent?)`: take `SharedPdf.uriFrom(intent)`; if it is not null, launch in `lifecycleScope` a coroutine that calls `SharedPdf.copyToAppStorage(this, uri)` and, if the result is not null, calls `vm.choose(result)` and sets the screen to the Player (`showLibrary = false`). To reach the view model and the `showLibrary` state from `handleIntent`, keep them as members: use `private val vm: MainViewModel by viewModels()` and a member `private val showLibraryState = mutableStateOf(true)`; `setContent` must use the same `vm` and read/write `showLibraryState` (use `var showLibrary by showLibraryState`). Keep every other behaviour of the screen as it is.
3. Clear the intent after handling (`intent.action = null` is enough) so a screen rotation does not open the file again. Use a member flag `handledIntent` set per intent if that is simpler.
4. If the copy fails, show a short `Toast` (`Could not open this PDF`).

### 4. Do not change
Recent files, saved position, playback, notification, theme and layouts.

## Acceptance checks (owner tests on the phone)
1. In Files or WhatsApp, open a PDF with `Open with` / `Share` and pick PDF Voice Reader: the app opens on the Player with the PDF loading and Play works.
2. Share a second PDF while the app is open and reading: it switches to the new PDF.
3. Close the app fully and tap the shared file in Recent files: it opens and resumes (the copy lives in the app).
4. Choose PDF (the picker) still works as before.
5. `./gradlew test` and `./gradlew assembleDebug` pass (if Gradle can't run, report DONE_UNVERIFIED per AGENTS.md).

Write `results/011-result.md` using `tasks/TEMPLATE.md`.
