# Review of task 101 (iOS scaffold and text pipeline)

Reviewed by Claude, 2026-11-09. Codex status: DONE_UNVERIFIED (cannot compile Swift here). Read against the Kotlin originals.

## Changed by Claude (behaviour parity with Android)
- TextCleaner.swift: CRLF and CR are normalised to LF before splitting lines (Kotlin lines() treats CRLF as one break; Swift .newlines would add an empty line and create a false paragraph break).
- SentenceChunker.swift: the long-sentence cut now searches up to and including index 600, like Kotlin lastIndexOf(' ', 600).

## Looks right
- Regex patterns, thresholds, UTF-16 lengths, paragraph/sentence splitting, merge rules, PageNavigator and all test cases match the Kotlin versions.

## Risks until the cloud build runs
- Swift compile errors cannot be ruled out (shorthand `guard let match`, closure forms); needs the green GitHub Actions run.
