# Result format (copy into results/NNN-result.md)

- Task: 008 Reopen the app without reloading the playing document
- Status: DONE_UNVERIFIED
- Summary: Added an in-process loaded-document snapshot shared through ReaderHolder. MainViewModel now initializes from the current speech state, restores completed documents without reloading or touching playback, and tracks extraction progress and completion in the snapshot. Required Gradle checks could not run because the Gradle wrapper download was blocked by the environment.
- Files changed: app/src/main/java/com/pdfvoicereader/app/speech/ReaderHolder.kt; app/src/main/java/com/pdfvoicereader/app/ui/MainViewModel.kt; results/008-result.md
- Commands run: `./gradlew test` — failed before Gradle started: `java.net.SocketException: Permission denied: no further information` while downloading `https://services.gradle.org/distributions/gradle-8.2.1-bin.zip`; `./gradlew assembleDebug` — failed before Gradle started with the same socket permission error.
- Acceptance checks: 1. PASS by code inspection; 2. PASS by code inspection; 3. PASS by code inspection; 4. PASS by code inspection; 5. PASS by code inspection; 6. FAIL — Gradle wrapper download was blocked, so tests and assembleDebug were not verified.
- Questions or problems: Owner should run `./gradlew test` and `./gradlew assembleDebug` in Android Studio or an environment with the Gradle distribution available, then perform the phone acceptance checks.
