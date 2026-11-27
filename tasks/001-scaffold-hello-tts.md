# Task 001: Project scaffold and "hello speech"

## Goal
An Android app that builds and, when a button is pressed, speaks one test sentence with Android TextToSpeech. This proves the toolchain and the speech side on a real phone.

## Requirements
1. Create a Gradle (Kotlin DSL) Android project in this folder (the project root is this folder, not a subfolder).
2. applicationId and package: `com.pdfvoicereader.app`. App name: `PDF Voice Reader`.
3. minSdk 26. Use the newest compileSdk and targetSdk whose platform is already installed in the local Android SDK. Do not download new SDK platforms without reporting it first.
4. Jetpack Compose with Material 3. Single activity `MainActivity`, single screen.
5. Screen content, simple and centred:
   - Title text: `PDF Voice Reader`
   - A large button `Speak test sentence`. On press it speaks: `This is a test of the PDF voice reader.`
   - A line of text showing the TextToSpeech state: `Voice ready` once initialised, or `Voice not available` if initialisation fails.
   - A line showing whether an offline voice exists: `Offline voice: yes` or `Offline voice: no`. Decide it by checking `TextToSpeech.getVoices()` for any voice for the device language where `isNetworkConnectionRequired` is false.
6. Put the speech code in its own small class `SpeechEngine` (package `com.pdfvoicereader.app.speech`) so it can be reused. Shut the engine down when the activity is destroyed.
7. Include the Gradle wrapper so `./gradlew` works. Add a standard `.gitignore` for Android.
8. Do not add any other libraries beyond those needed for Compose and Material 3.

## Acceptance checks
1. `./gradlew assembleDebug` succeeds.
2. The debug APK path is reported in the result file.
3. `./gradlew test` runs (it may have no tests yet) and succeeds.
4. State which Android SDK platform and Gradle/AGP versions were used.

## Out of scope
PDF handling, background playback, notifications, database, Hilt, any extra screens.
