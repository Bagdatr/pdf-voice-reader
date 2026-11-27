# Review of task 006 (background playback)

Reviewed by Claude, 2026-10-28. Codex status: DONE_UNVERIFIED.

## Fixed by Claude
- TtsPlayer: MediaItemData has no public constructor in Media3 1.2.1; now uses MediaItemData.Builder (would not compile).
- PlaybackService: audio focus was dropped as soon as speech paused, so reading never resumed after a call. Focus is now kept while waiting to resume.
- MainViewModel: the foreground service now starts only when a document is loaded (avoids a start-without-notification crash).

## Risks to check on the phone
- Notification next/previous buttons may not appear; Media3 may hide them for a one-item playlist.
- If the Activity is closed while the service plays, a new screen has an empty document list (needs the library/saved position task).
- Android may ask for notification permission on first Play only.

## Crash found on phone (screen off then on)
ForegroundServiceDidNotStartInTimeException: Media3 did not call startForeground in time. Fixed by Claude: PlaybackService.onStartCommand posts its own media-playback notification (id 1001, same as the Media3 default so Media3 replaces it).
