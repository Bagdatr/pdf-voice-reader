# Architect review of task 003

Status: code reviewed by reading only. Build and phone test pending (owner).

## Fixed by the architect
- MainActivity imported `androidx.compose.foundation.layout.weight`, which does not exist (weight is a member of the Row and Column scopes). The import would stop the build, so it was removed.

## Looks correct
- Exact resume: `onRangeStart` offsets are kept as an absolute offset, pause stores the last word start, play speaks the rest of the sentence from there, and any index change resets the offset.
- Chunking has a hard 600-character limit, never merges across a paragraph, and the tests cover it.
- PageNavigator logic and tests are correct; Next and Previous while paused only move the position.

## Small issues for task 004
1. `onStart` should be ignored when speech was stopped, otherwise a late callback can show Playing after Pause.
2. `stopped`, `resumeOffset`, `latestWordOffset` and `spokenBase` are written from the speech callback thread; mark them `@Volatile`.
3. Short sentences merge only while the current chunk is under 150 characters, so some chunks stay short and add small gaps. Merge up to 400 characters if gaps are audible.
4. onError does nothing, so an engine error leaves the state on Playing.
5. `Prev page` from the middle of a page goes to the previous page, not the start of the current page.
