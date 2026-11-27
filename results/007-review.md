# Review of task 007 (library and saved position)

Reviewed by Claude, 2026-10-28. Codex status: DONE_UNVERIFIED.

## Fixed by Claude
- `catch (_: Exception)` is not allowed in Kotlin 1.9 (LibraryEntry.kt, MainActivity.kt); now a named parameter. Would not compile.
- MainViewModel: when switching files, the old file's position could be saved under the new file's uri. currentUri is now set only after the new document state is reset.
- MainViewModel: saved position could be overwritten with sentence 1 before it was restored. Saving is skipped while a restore is pending.
- MainViewModel: opening a file cleared the in-memory Recent list; it is now kept.

## Notes
- Two collectors on engine.state in the view model do similar work; harmless, tidy later.
- onCleared uses runBlocking for a last save (small file write, acceptable).
- Recent files only show when no document is loaded; there is no button yet to return to the list without restarting the app.
