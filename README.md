# Live Translator

An Android app that uses the camera to recognize text in view and translate it live. It is built with Kotlin, Jetpack Compose, CameraX, and Google ML Kit.

## Features

- Live camera preview with on-device text recognition
- Translate recognized text with ML Kit's downloadable translation models
- Choose source and target languages in the app
- Camera permission is requested at launch

## Requirements

- Android Studio with Android SDK 35
- JDK 17
- Android device or emulator running Android 6.0 (API 23) or later; camera access is required for live scanning

## Build and run

1. Open this repository in Android Studio and allow Gradle sync to finish, or run `./gradlew assembleDebug`.
2. Run the `app` configuration on a device or emulator and grant camera access.
3. The first use of a language pair may download its translation model. An internet connection may be needed for that download; translations are performed on-device after the model is available.

Pushes to `main`, pull requests, and manual workflow runs build the debug APK. Download `app-debug` from the run's **Artifacts** section.

The app uses ML Kit's Latin text-recognition model. Source and target language choices are listed in the app; translation availability depends on ML Kit's supported language models.

## Project structure

- `app/src/main/java/com/example/livetranslator/MainActivity.kt` — Compose UI, CameraX preview, text recognition, and translation
- `app/src/main/AndroidManifest.xml` — app declaration and camera permission
- `app/build.gradle.kts` — Android and ML Kit dependencies
