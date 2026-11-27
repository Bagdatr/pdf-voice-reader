# Architect review of task 002

Status: code reviewed by reading only. Build and phone test pending (owner, Android Studio).

## Looks correct
- PdfBox-Android calls, per-page extraction on Dispatchers.IO, failure returned as a result type.
- ViewModel holds the engine and state, so rotation keeps the document and speech.
- Cleaner and chunker logic matches the spec for normal text.

## Problems to fix in task 003 (after the build and phone test)
1. SentenceChunker can exceed 1000 characters: a chunk under 200 characters is merged with a piece of up to 1000 characters. Spec says no chunk may exceed 1000.
2. SpeechEngine speaks one chunk at a time and chains in onDone. The spec asked to queue up to 5 chunks ahead; this can leave a small gap between sentences. Listen for gaps on the phone first.
3. onDone should also ignore a callback whose chunk index is not the current index, not only rely on the stopped flag.
4. After the document ends, Play replays only the last sentence. Should restart from the beginning or stay disabled.
5. Text is cleaned twice per page in MainViewModel (once for chunks, once for the character count).
6. Code is written as long one-line statements joined with semicolons. Reformat to one statement per line; no behaviour change.
7. Tests are thin: no test for the 1000-character bound with mixed short and long sentences, and no test for a mid-line hyphen.
