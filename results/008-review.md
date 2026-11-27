# Review of task 008 (reattach to playing document)

Reviewed by Claude, 2026-11-09. Codex status: DONE_UNVERIFIED. No compile errors found by reading.

## Changed by Claude
- MainViewModel.choose: explicit `loaded != null` check instead of relying on a smart cast from a safe-call comparison.

## Notes
- If the screen is closed while extraction is still running (first seconds), the next launch reloads the document; the saved position is not restored in that case because the library list is not loaded yet at that moment. Rare, accepted for now.
- A failed PDF stays in the holder as incomplete, so each app start retries it once and shows "Could not open this PDF". Acceptable.
- Two collectors on engine.state in the view model still do similar work; tidy later.
