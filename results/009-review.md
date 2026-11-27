# Review of task 009 (Library and Player screens)

Reviewed by Claude, 2026-11-09. Codex status: DONE_UNVERIFIED.

## Fixed by Claude (would not compile)
- PlayerScreen.kt: invalid import `androidx.compose.foundation.layout.weight` removed (same mistake as task 003).
- PlayerScreen.kt: KeyboardOptions import must be `androidx.compose.foundation.text.KeyboardOptions`.
- PlayerScreen.kt and LibraryScreen.kt: LinearProgressIndicator with a lambda needs Material3 1.2+; this project uses BOM 2023.10.01 (Material3 1.1), so the progress is passed as a Float.
- LibraryScreen.kt: clickable Card is experimental in Material3 1.1; added @OptIn(ExperimentalMaterial3Api::class).
- PlayerScreen.kt: corrupted middle-dot characters in the extraction line (encoding).

## Layout fix
- LibraryScreen.kt: the Recent files list now has weight(1f) so the voice status line stays visible.

## Note for the future
- Upgrade the Compose BOM when Android Studio and AGP allow it; then the lambda progress form can come back.
