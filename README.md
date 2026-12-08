# NoteSync

A voice-assisted AI lecture notebook for Android built with **Jetpack Compose**, **Firebase AI Logic (Gemini)**, and **Cloud Firestore**. Record or paste lectures, snap whiteboard photos, and automatically turn them into structured notes, misheard-word repairs, formulas, flashcards, mind maps, and an interactive study chat—synced across devices.

---

## Features

- **Voice & Whiteboard Capture**
  - On-device speech-to-text transcription (`SpeechRecognizer`) with live audio level feedback, plus manual text/transcript editing.
  - Attach whiteboard photos from the camera or gallery for multimodal AI analysis.
- **AI Lecture Studio** (powered by Firebase AI Logic)
  - **Structured Notes**: Executive summary, organized note sections, and automatic **misheard-word corrections** (`heard` -> `corrected` with context reason).
  - **Highlights**: Extracted formulas/equations, key definitions, and exam highlights.
  - **Flashcards**: AI-generated study cards with review count and mastery tracking.
  - **Mind Map**: Hierarchical concept nodes generated from lecture content.
  - **Ask AI**: Notebook chat grounded in the lecture transcript and notes.
- **Library & Cloud Sync**
  - Organize lectures by subject, search across notes and tags, and pin important lectures.
  - **Google Sign-In** (via Android Credential Manager + Firebase Auth) with real-time Cloud Firestore sync.
  - **Guest Mode**: Volatile in-memory session for trying the app without signing in.

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose (Material 3), Edge-to-Edge UI
- **AI**: Firebase AI Logic (`firebase-ai`) with `gemini-4-hydrogen` (primary) and `gemini-3.5-flash-lite` (fallback)
- **Backend & Auth**: Firebase Auth, Cloud Firestore, Firebase App Check (Debug & reCAPTCHA providers), Android Credential Manager
- **Media & Images**: Android `SpeechRecognizer`, `FileProvider`, Coil Compose
- **Build**: Android Gradle Plugin `9.1.1`, Gradle Kotlin DSL, `compileSdk 36`, `targetSdk 36`, `minSdk 24`, Java 11

---

## Project Structure

```text
notesync/
├── app/
│   ├── build.gradle.kts                 # App module Gradle configuration & dependencies
│   ├── google-services.json             # Firebase configuration
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/example/
│       │       ├── MainActivity.kt      # App entry point, auth/guest routing, App Check init
│       │       ├── ai/                  # LectureAiService (Gemini structured output & chat)
│       │       ├── capture/             # VoiceCaptureManager (speech & image capture)
│       │       ├── core/                # AppCheckHelper, GoogleAuthHelper, FirestoreErrorHandler
│       │       ├── data/                # Models & LectraRepository (Firestore + GuestMemoryStore)
│       │       └── ui/                  # Compose screens, tabs, ViewModels, theme, components
│       ├── test/                        # Unit & Robolectric tests
│       └── androidTest/                 # Instrumented tests
├── firebase.json                        # Firestore database & emulator config
├── firebase-blueprint.json              # Data schema blueprint
├── firestore.rules                      # Firestore security & validation rules
├── firestore.test.js                    # Firestore rules tests
└── gradle/libs.versions.toml            # Version catalog
```

---

## Running Locally

### Prerequisites
- [Android Studio](https://developer.android.com/studio) with Android SDK 36 and JDK 11+
- A physical Android device or emulator (note: on-device speech recognition requires a device/emulator with a `RecognitionService` such as Google Speech Services; manual note input and whiteboard photo selection work everywhere)

### Setup
1. **Open the project** in Android Studio (`File -> Open` -> select the `notesync` directory) and let Gradle sync.
2. **Environment file (optional)**: NoteSync uses **Firebase AI Logic (App Check)** and **Cloud Firestore**, so no manual `GEMINI_API_KEY` is required (see `.env.example`).
3. **Debug signing**: `app/build.gradle.kts` references `debug.keystore` for `debugConfig`. If `debug.keystore` is not present locally, either generate one in the project root or update the `debug` build type in `app/build.gradle.kts` to use Android Studio's default debug signing.
4. **Run** the `app` configuration on an emulator or physical device.

### Firestore Rules Testing (Optional)
If you have the Firebase CLI installed, you can test the Firestore security rules against the local emulator configured in `firebase.json` (port `8085`) using `firestore.test.js`.
