# Lectra — Voice-Assisted AI Lecture Studio

Lectra is a voice-first Android study notebook that turns messy live classroom speech and whiteboard photos into accurate, corrected lecture notes, executive summaries, key formulas and exam highlights, interactive flashcards, visual mind maps, and a grounded lecture chat—automatically synced across all your devices.

## User Review & Critical Decisions

> [!IMPORTANT]
> Your Phase 1 preferences are locked into this plan below. One platform highlight to confirm: instead of asking you to paste and manage a manual Gemini API key, Lectra will use **Firebase AI Logic** with App Check alongside **Firestore + Google Sign-In** so both Gemini AI and multi-device sync work securely out of the box after a one-tap Firebase setup approval during the build.

- **Confirmed — Capture Workflow**: Live voice speech-to-text capture paired with whiteboard photo scanning (both camera capture and zero-permission Android Photo Picker), processed together by Gemini on one tap to fix misheard words and extract board equations/diagrams.
- **Confirmed — AI Study Studio**: Full 5-tool notebook studio per lecture: (1) Corrected Structured Notes with misheard-word fix log, (2) Summary + Key Formulas, Definitions & Exam Highlights, (3) Interactive Flashcards with mastery tracking, (4) Pan-and-zoom Visual Mind Map, and (5) Grounded Notebook Chat.
- **Confirmed — Visual Aesthetic**: **Dark Focus Studio** in deep slate and electric indigo with high-contrast academic accents and custom bundled typography.
- **Confirmed — Organization & Sync**: Subject/course folders with custom color accents, searchable topic tags, and real-time multi-device sync via Firebase Firestore gated by Google Sign-In.

---

## 1. Overview & Core Concept

- **What It Does**: During class, students tap the microphone to continuously capture what the instructor says as live text—even when speech recognition garbles technical terms or accents—and snap or attach photos of the whiteboard. With a single tap on **"Process Lecture"**, Gemini repairs misheard academic terminology using subject context and board visuals, then builds a complete NotebookLM-style study pack saved to the cloud.
- **Target Audience / Persona**: University and high-school students attending fast-paced lectures who want effortless hands-free note capture and instant exam-prep artifacts accessible across phones and tablets.
- **Key Value**: Eliminates the gap between raw, error-prone classroom dictation and structured revision material—turning a 45-minute spoken lecture + messy board snapshot into clean notes, formulas, flashcards, a mind map, and an interactive study tutor in seconds.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Instant Cloud Onboarding (Google Sign-In)**:
   - First-time users land on an atmospheric Dark Focus Studio welcome screen featuring custom hero artwork and a single **"Sign in with Google"** action (using Jetpack Credential Manager) with silent auto sign-in on return visits.
   - Signing in immediately unlocks their private, real-time synced workspace across devices.

2. **Library & Subject Organization (Home)**:
   - Displays a horizontal strip of color-coded **Subject / Course Folders** (e.g., *Organic Chemistry*, *Operating Systems*, *Calculus II*) plus a `+ New Subject` action and an **"All Lectures"** filter.
   - Below sits a searchable, tag-filterable feed of lecture cards showing title, subject badge, tag chips, flashcard mastery progress, and sync status.
   - A prominent glowing electric-indigo **Record Lecture** Floating Action Button (FAB) launches live capture from anywhere.

3. **Live Lecture Capture + Whiteboard Scanner**:
   - **Top Bar**: Pick or create the Subject folder, enter an optional lecture title/topic hint (helps Gemini fix domain jargon accurately), and add topic tags.
   - **Live Voice Stage**: Animated audio waveform ring synced to voice RMS level, live recording timer, continuous `SpeechRecognizer` transcript box that users can also tap to edit or paste notes into if the room is quiet.
   - **Whiteboard Strip**: Snap a photo directly with the camera (`TakePicture` via `FileProvider`) or attach board slides via the zero-permission Android Photo Picker (`PickVisualMedia`). Thumbnails appear in a horizontal strip with instant remove/preview controls.
   - **One-Tap AI Transform ("Process with Gemini")**: Sends the raw transcript, subject context, and attached whiteboard bitmaps (resized safely under payload limits) to Gemini with live progress stages (*Fixing misheard words → Structuring notes & formulas → Building flashcards & mind map → Syncing to cloud*).

4. **Notebook Study Studio (5-Tab Workspace)**:
   - Opening any lecture enters a tabbed study workspace with a subtle subject-tinted header and overflow actions (edit tags/subject, re-generate studio pack, delete):
     - **Notes**: Clean structured headings, bullet takeaways, and a collapsible **"Word Fixes Applied"** badge showing exact misheard-to-corrected repairs (e.g., *"my toes is" → "mitosis"*, *"eigen valleys" → "eigenvalues"*) alongside a toggle to inspect the original raw transcript.
     - **Highlights**: Executive summary card, high-yield **Exam Highlights** callouts, **Key Formulas / Equations** styled in monospace blocks, and expandable **Core Definitions** glossary cards.
     - **Flashcards**: Full-width tactile 3D flip cards (Front: Question/Term, Back: Answer + Hint), mastery progress bar, quick **"Needs Review"** vs **"Mastered"** buttons (persisted to Firestore), shuffle toggle, and manual card creation.
     - **Mind Map**: Custom interactive Jetpack Compose `Canvas` displaying a central lecture root node radiating out to color-coded branch nodes and leaf concepts. Supports smooth pan and pinch-to-zoom gestures, reset-view button, and tapping any node to open a concise explanation sheet.
     - **Ask Chat**: NotebookLM-style conversational Q&A grounded strictly in the lecture's notes, transcript, formulas, and whiteboard analysis. Includes contextual starter chips (*"Explain the hardest concept simply"*, *"Quiz me on exam highlights"*, *"Summarize formulas"*) and live streaming responses saved to the lecture's cloud chat history.

### Visual Identity & Theme

- **Aesthetic Direction**: **Dark Focus Studio** — calm, editorial, late-night study elegance with crisp surface hierarchy, subtle radial indigo ambient glow behind hero headers, and zero harsh white glare.
- **Color Palette & Mood** (Material 3 Dark ColorScheme tokens):
  - `background` / Deep Slate Canvas: `#0B0F19`
  - `surface` / Primary Card Slate: `#131B2E`
  - `surfaceVariant` / Elevated Input & Chip Slate: `#1C2742`
  - `outlineVariant` / Hairline Borders: `#2A3859`
  - `primary` / Electric Indigo: `#6366F1` (highlight container `#312E81`, vibrant text `#A5B4FC`)
  - `secondary` / Luminous Cyan (voice waveform, mind-map accent): `#22D3EE`
  - `tertiary` / Warm Amber (exam highlights, formulas, mastery stars): `#F59E0B`
  - `onBackground` / Soft Chalk White: `#F1F5F9`
  - `onSurfaceVariant` / Cool Muted Slate: `#94A3B8`
- **Typography & Hierarchy** (Bundled locally via `font-util`):
  - **Display & Headings**: `Space Grotesk` — geometric, modern academic authority for screen titles, subject headers, and mind map nodes.
  - **Body & Notes**: `Plus Jakarta Sans` — clean, ultra-legible reading rhythm for long-form notes, summaries, and chat replies.
  - **Formulas, Timers & Transcript Diffs**: `JetBrains Mono` — crisp technical clarity for equations, recording timers, and misheard-word diff pills.
- **Component Styling & Layout**:
  - Material 3 cards with `16.dp`–`20.dp` rounded corners, subtle `1.dp` hairline borders (`outlineVariant`), and generous `16.dp` screen margins on an `8.dp` grid.
  - Full edge-to-edge rendering (`enableEdgeToEdge()`) with proper status bar and navigation bar inset handling, plus adaptive `NavigationRail` / max-width constraints (`600.dp`) on tablets and foldables.
  - All interactive targets enforce `>= 48.dp` touch sizes and meaningful accessibility descriptions.

### Interactive Feedback & Motion

- **Live Recording Pulse**: Spring-animated concentric indigo/cyan waveform rings driven by real microphone decibel levels during capture.
- **Flashcard Flip**: Smooth `animateFloatAsState` 3D Y-axis rotation (`graphicsLayer { rotationY }`) with card elevation shift.
- **AI Processing Stepper**: Animated step indicator showing real progress during Gemini structured generation, plus live token-by-token streaming in Notebook Chat.
- **Empty & Error States**: Friendly illustrated empty states for new subjects/lectures, inline retry banners for real AI/network errors (never silent mocks), and Snackbar confirmations for cloud sync and card mastery updates.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Multimodal Capture (Live SpeechRecognizer + Whiteboard Photo Picker / Camera)**
  - *Chosen Approach*: Use Android's `SpeechRecognizer` in continuous auto-restarting loop mode so students immediately see live words during class, paired with zero-permission `PickVisualMedia` photo picker and on-demand `TakePicture` camera capture for whiteboard snapshots—then send the full transcript + whiteboard bitmaps together to Gemini.
  - *Why*: Directly fulfills the core workflow ("record whatever mam said, press enter, fix misheard words") while letting students see text in real time, edit/append typos manually, and stay 100% compliant with Google Play permissions (only requesting `RECORD_AUDIO` when recording, and zero broad storage permissions).
  - *Alternatives Considered*: Raw audio-only recording without live preview was passed over because students in class benefit from seeing confirmation that speech is being captured and being able to type quick cues alongside speech.

- **Decision 2 — Gemini via Firebase AI Logic (No Manual API Key Needed)**
  - *Chosen Approach*: Route all Gemini multimodal analysis, structured JSON study-pack generation, and streaming notebook chat through **Firebase AI Logic** (`Firebase.ai`) protected by Firebase App Check, using `gemini-4-hydrogen` (`ThinkingLevel.LOW`) as primary with automatic split-timeout failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
  - *Why*: Keeps secrets completely off the device, eliminates manual API key configuration, supports multimodal text + whiteboard image inputs, and guarantees reliable latency with schema-enforced raw JSON outputs (`Schema.obj`) for notes, word fixes, highlights, flashcards, and mind-map nodes.
  - *Alternatives Considered*: Direct REST/Retrofit calls with a user-supplied `GEMINI_API_KEY` were passed over because Firebase AI Logic is natively provisioned, more secure, and works seamlessly with the app's Firebase backend.

- **Decision 3 — Multi-Device Cloud Sync via Firebase Firestore + Google Sign-In**
  - *Chosen Approach*: Store subjects, lectures (notes, raw transcript, word corrections, summary, formulas, definitions, exam highlights, mind map JSON tree), flashcards (with mastery state), and notebook chat turns in Firestore, isolated per authenticated user via Google Sign-In (`CredentialManager`) and strict `firestore.rules`.
  - *Why*: Provides instant real-time sync across phones and tablets with offline caching built into the Firestore SDK, zero-trust per-user data isolation, and clean separation of high-write items (flashcard mastery, chat messages) from lecture documents.
  - *Alternatives Considered*: Local Room-only storage was ruled out because cross-device cloud sync is a core requirement. Storing large full-resolution whiteboard binaries directly in Firestore documents is avoided (Firestore has a 1 MiB document limit)—instead, Gemini extracts all whiteboard text, equations, and diagram descriptions directly into the synced lecture notes & highlights while keeping optional compact thumbnail previews lightweight.

- **Decision 4 — Custom Compose Canvas Mind Map**
  - *Chosen Approach*: Build a native Jetpack Compose `Canvas` radial tree layout engine with bezier branch curves, `detectTransformGestures` for smooth pan/zoom, and interactive node hit-testing to open a node detail bottom sheet.
  - *Why*: Fast, crisp at any zoom level, zero WebView overhead, fully theme-matched to Dark Focus Studio, and works reliably offline once synced.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                         Jetpack Compose UI (MVVM)                          │
│                                                                            │
│  ┌───────────────┐   ┌─────────────────────┐   ┌────────────────────────┐  │
│  │  Auth Screen  │──▶│  Library & Subjects │──▶│  Live Capture Studio   │  │
│  │ Google SignIn │   │ Folders/Tags/Search │   │ Voice + Whiteboard Cam │  │
│  └───────────────┘   └──────────┬──────────┘   └───────────┬────────────┘  │
│                                 │                          │               │
│                                 ▼                          ▼               │
│                      ┌──────────────────────────────────────────────────┐  │
│                      │           Lecture Notebook Studio                │  │
│                      │  [Notes] [Highlights] [Flashcards] [Map] [Chat]  │  │
│                      └──────────────────────────┬───────────────────────┘  │
└─────────────────────────────────────────────────┼──────────────────────────┘
                                                  │ StateFlow / Events
┌─────────────────────────────────────────────────▼──────────────────────────┐
│                        ViewModels & Domain Services                        │
│  ┌────────────────┐  ┌─────────────────────┐  ┌─────────────────────────┐  │
│  │  AuthViewModel │  │  LibraryViewModel   │  │   Capture & Studio VMs  │  │
│  │  CredentialMgr │  │ Subjects + Lectures │  │ Speech + Gemini + Sync  │  │
│  └───────┬────────┘  └──────────┬──────────┘  └───────┬────────┬────────┘  │
└──────────┼──────────────────────┼─────────────────────┼────────┼───────────┘
           │                      │                     │        │
           ▼                      ▼                     ▼        ▼
┌──────────────────────┐ ┌─────────────────────────┐ ┌───────────────────────┐
│   Firebase Auth +    │ │  Firestore Repository   │ │  Gemini AI Service    │
│   App Check Guard    │ │ (Named Database ID)     │ │  (Firebase.ai)        │
│                      │ │                         │ │                       │
│ • Google Sign-In     │ │ • subjects (by userId)  │ │ • gemini-4-hydrogen   │
│ • Auto Sign-In       │ │ • lectures (by userId)  │ │   (ThinkingLevel.LOW) │
│ • Debug/reCAPTCHA    │ │ • flashcards subcoll.   │ │ • failover to         │
│   App Check token    │ │ • chatMessages subcoll. │ │   3.5-flash-lite      │
└──────────────────────┘ └─────────────────────────┘ └───────────────────────┘
```

### Data Model & State

All cloud collections are strictly isolated by `userId == request.auth.uid` and backed by unit-tested `firestore.rules`:

- **Subject** (`subjects/{subjectId}`):
  - `userId`, `name`, `courseCode`, `colorHex`, `iconKey`, `createdAt`, `updatedAt`.
- **Lecture** (`lectures/{lectureId}`):
  - `userId`, `subjectId`, `title`, `tags` (list of strings), `durationSeconds`, `whiteboardCount`, `rawTranscript`, `cleanedNotes` (structured sections list), `wordCorrections` (list of `{heard, corrected, context}`), `summary`, `formulas` (list of `{label, expression, explanation}`), `definitions` (list of `{term, definition}`), `examHighlights` (list of strings), `mindMapNodes` (hierarchical flat node list `{id, parentId, label, detail, branchIndex}`), `masteredCount`, `flashcardCount`, `createdAt`, `updatedAt`.
- **Flashcard** (`lectures/{lectureId}/flashcards/{cardId}`):
  - `userId`, `front`, `back`, `hint`, `mastered` (Boolean), `reviewCount`, `createdAt`, `updatedAt`.
- **ChatMessage** (`lectures/{lectureId}/chatMessages/{messageId}`):
  - `userId`, `role` (`"user"` | `"model"`), `text`, `createdAt`.

### Interactive Component & State Mapping

- **Auth Gate (`AuthViewModel`)**: Attempts silent `GetGoogleIdOption` auto sign-in on launch; falls back to interactive `GetSignInWithGoogleOption` button; wraps authenticated app tree in `key(uid)` so switching accounts completely resets ViewModels and listeners.
- **Library Screen (`LibraryViewModel`)**: Subscribes to real-time Firestore snapshot flows for `subjects` and `lectures` scoped by `userId`. Selecting a subject folder, tapping tag chips, or typing in the search bar updates reactive filter `StateFlow`s via `combine`. Creating/deleting subjects validates input before calling repository mutations that return `Result<T>`.
- **Live Capture Screen (`CaptureViewModel`)**: Requests `RECORD_AUDIO` runtime permission before starting `SpeechRecognizer`. Accumulates partial and final speech segments cleanly across recognizer restarts, tracks live duration + RMS voice amplitude, accepts manual edits, and attaches whiteboard bitmaps from `PickVisualMedia` or `TakePicture`. Tapping **"Process Lecture"** invokes `LectureAiService.generateStudyPack(subjectName, titleHint, rawTranscript, whiteboardBitmaps)` using streaming structured JSON (`Schema.obj`), then batch-writes the resulting Lecture + Flashcards to Firestore and navigates directly into the new Lecture Studio.
- **Lecture Studio Screen (`LectureStudioViewModel`)**: Observes the selected lecture document, its `flashcards` subcollection, and its `chatMessages` subcollection in real time.
  - Flipping and marking a flashcard mastered/unmastered updates Firestore immediately and recalculates mastery counters.
  - Adding a custom flashcard validates non-empty front/back and writes to the subcollection.
  - Panning/zooming the Mind Map updates Compose gesture transform state; tapping a node resolves hit-test bounds and opens its detail sheet.
  - Sending a message in Notebook Chat streams tokens from Gemini with full lecture context (cleaned notes, formulas, definitions, raw transcript) via `startChat` + `sendMessageStream`, then persists both user and model turns to `chatMessages`.

### Key Sequences & Integrations

- **Gemini AI Pipeline (`Firebase.ai`)**:
  - `configureAppCheck(this, intent)` runs in `MainActivity.onCreate()` before Compose UI or ViewModels.
  - Study-pack generation streams strict JSON (`responseMimeType = "application/json"`, `responseSchema = studyPackSchema`, `maxOutputTokens = 8192`) on `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with `25s -> 35s` split-timeout failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
  - Notebook Chat streams markdown-clean conversational responses grounded strictly in the lecture content with the same failover guard and full cancellation propagation.
- **Permissions & Play Policy Compliance**:
  - `INTERNET` and `RECORD_AUDIO` declared in manifest; `RECORD_AUDIO` requested at runtime with graceful denied-state guidance (users can still type/paste lecture notes or scan whiteboards).
  - Whiteboard photos use zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`) and standard camera capture (`ActivityResultContracts.TakePicture` via `FileProvider`)—zero broad storage permissions (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`).
