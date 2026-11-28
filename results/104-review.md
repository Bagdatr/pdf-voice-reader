# Review of task 104 (Claude)

Codex output matched the task, used only iOS 16 APIs and ported the Android guards (no save before restore, no save under another file, restore only when enough chunks exist, fall back to chunk 0, 3 second throttle).

Changed by Claude (3):
1. File name sanitizing in `PdfFileStore` used a long inline `map` with a ternary and several `||`; the Swift type checker can reject such expressions as too complex. Replaced with a plain loop.
2. Files opened from other apps are copied by iOS into `Documents/Inbox`; after import the Inbox copy is now removed so storage is not doubled.
3. `ReaderViewModel`, `LibraryView` and `ContentView` were written as dense one-liners with semicolons; rewritten one statement per line, logic unchanged (save logic moved into `engineChanged`, removed the pointless `currentFileName = nil` step).

Not changed: the three new test files (dense but correct; expectations checked by hand against the code).

Known limits: ended documents resume at the last sentence; several saves happen while paused (every engine change), cheap because the file is tiny.
