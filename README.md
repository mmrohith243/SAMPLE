# GalleryMind AI — From Screenshots to Smart Actions

Native Android application built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **MVVM + Repository Pattern**, **Room (16 entities + 2 FTS4 virtual search tables)**, **DataStore**, **Hilt**, **WorkManager**, **AlarmManager**, **CameraX**, **Coil**, and **bundled offline Google ML Kit OCR & Image Labeling**.

Designed directly from `GalleryMind-Interactive.zip` (`manifest.json` + `code.js`), faithfully preserving all **30 screens**, exact Light & Dark theme color tokens, diagonal `#2563EB → #7C3AED` gradient, **bundled `Poppins SemiBold` + `Inter Regular/SemiBold` typography**, 19 custom Figma vector stroke icons, elevated central AI Scan bottom navigation button, and modal dialogs/overlays.

---

## Key Features & 5 On-Device AI Modules

| Module | Algorithm / Engine | Purpose |
| --- | --- | --- |
| **SnapAction AI** | ML Kit Text Recognition (`16.0.1`) + Deterministic NLP Date/Time/Category/Priority extractor | Converts screenshots into editable task suggestions (supports Indian `DD/MM/YYYY`, `18 January 2027`, `Jan 18`, `Tomorrow`, `Next Monday`, `5 PM`, flags ambiguous dates, never invents missing deadlines). |
| **DeadlineGuard AI** | Deterministic urgency evaluator + `AlarmManager` + `WorkManager` (`DeadlineMonitorWorker`) | Calculates remaining time, detects overdue/critical/soon tasks, suggests early alerts, avoids duplicates, reschedules on edits/reboots (`BootCompletedReceiver`), cancels on completion/deletion. |
| **GroupMind AI** | **TF-IDF vectorization + Cosine Similarity** | Clusters related screenshots into smart subject groups (Computer Vision, Software Testing, Operating Systems, etc.) and detects **Revised Notices** with differing deadlines while keeping revision history. |
| **ContextGuard AI** | Regex + **Luhn card validation** + heuristic privacy engine | Flags OTPs, PAN IDs, Aadhaar-like IDs, payment cards, UPI/IFSC/bank info, and credentials. Supports blurring sensitive previews, masking extracted text, redacting notifications, and deleting analysis history while preserving original photos. |
| **ScheduleSense AI** | Interval sweep overlap detector + free-slot finder | Detects overlapping events/timed tasks, calculates exact overlap duration in minutes, visualizes conflict timelines, and suggests genuinely free alternative slots (never reschedules automatically without confirmation). |

---

## All 30 Screens

1. **Onboarding & Setup**: `01` Splash · `02` Smart gallery · `03` Screenshot analysis · `04` Smart reminders · `05` Welcome & personalisation · `06` Permissions
2. **Dashboard & Gallery**: `07` Home Dashboard · `08` Smart Gallery · `09` Albums · `10` Screenshots · `11` Photo viewer (dark `#101522`)
3. **AI Image Analysis**: `12` AI Scan (Gallery / Screenshot / CameraX) · `13` AI Scanning (live 5-stage progress) · `14` SnapAction AI Results · `15` Extracted text (OCR highlights, edit, copy, share, save)
4. **Tasks & Reminders**: `16` New/Edit task · `17` My Tasks (animated progress ring) · `18` Task details · `19` DeadlineGuard AI · `20` Set reminder · `21` Calendar
5. **Intelligent AI Features**: `22` ScheduleSense AI · `23` GroupMind AI · `24` Revised notice detection · `25` ContextGuard AI · `26` Smart search (Room FTS4)
6. **Notifications & Settings**: `27` Notifications · `28` Favourites · `29` Profile (7-day activity chart) · `30` Settings (Light/Dark/System theme, AI/Notification/Privacy toggles, optional Demo Mode)

---

## Project Structure

```
GalleryMindAI/
├── app/               # Native Android Jetpack Compose app (com.gallerymind.ai)
│   └── src/main/java/com/gallerymind/ai/
│       ├── ai/        # ocr, snapaction, deadlineguard, groupmind, contextguard, schedulesense
│       ├── core/      # network (opt-in backend client), notifications, permissions, utils
│       ├── data/      # dao, database, entity (16 + 2 FTS4), local, preferences, repository
│       ├── di/        # Hilt DatabaseModule & OcrModule
│       ├── receiver/  # ReminderReceiver, BootCompletedReceiver, NotificationActionReceiver
│       ├── worker/    # DeadlineMonitorWorker, RescheduleRemindersWorker
│       └── ui/        # theme, components, navigation + all 30 screens
└── backend/           # Optional Kotlin + Ktor + SQLite backend (:backend)
    ├── Dockerfile
    ├── .env.example
    ├── schema.sql
    └── src/main/kotlin/com/gallerymind/backend/
```

## Optional Secure Backend (`:backend`)

All core features stay **100% offline**. When you want cross-device task/event backup or optional Gemini-powered enhancement, run the included Ktor server:

```bash
# Windows
gradlew.bat :backend:run

# Run backend integration tests
gradlew.bat :backend:test
```

See [backend/README.md](backend/README.md) for environment variables (`GEMINI_API_KEY`, `BACKEND_TOKEN_SECRET`, `RATE_LIMIT_PER_MIN`). No secrets are ever embedded in the APK; the backend enforces explicit `consentGranted=true` and server-side PII redaction before calling Gemini, and falls back to deterministic NLP automatically when no API key is set.

---

## Tech Stack & Versions

- **Gradle**: `9.6.0` · **AGP**: `9.5.3` · **Kotlin**: `2.2.10` · **KSP**: `2.3.16`
- **compileSdk / targetSdk**: `37` · **minSdk**: `26` · **JDK**: `17+` (verified with Android Studio JBR `25.0.4.1`)
- **Compose BOM**: `2026.02.01` · **Navigation Compose**: `2.9.7` · **Coil**: `2.7.0`
- **Room**: `2.8.5` · **Hilt**: `2.59.2` (`androidx.hilt` `1.3.0`) · **DataStore**: `1.1.7` · **WorkManager**: `2.10.2`
- **CameraX**: `1.4.2` · **ML Kit Text Recognition**: `16.0.1` (bundled offline) · **ML Kit Image Labeling**: `17.0.9` (bundled offline)

---

## Setup & Build Instructions

1. Open `GalleryMindAI` in **Android Studio**.
2. Ensure Android SDK Platform `37` (or matching installed SDK) and JDK 17+ are configured.
3. Build, test, and lint from terminal:

```bash
# Windows
gradlew.bat assembleDebug testDebugUnitTest lintDebug

# macOS / Linux
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Evaluating Without Personal Screenshots (Optional Demo Mode)

Normal app operation never uses hardcoded statistics, fake photos, or simulated OCR. To evaluate every intelligent feature on a clean emulator or test device:

1. Complete onboarding (or tap **Skip**).
2. Open **Profile → Settings → Demo mode (Optional) → Load demo sample data**.
3. This renders **real text-bearing notice PNG images** onto internal storage and executes **real Google ML Kit OCR** on them, triggering:
   - Computer Vision assignment + Revised deadline notice detection (`GroupMind AI`)
   - Project review & Examination timetable clustering (`GroupMind AI`)
   - Bank OTP / UPI privacy warning (`ContextGuard AI`)
   - Overlapping Project Meeting & Technical Seminar (`ScheduleSense AI`)
4. Use **Clear demo sample data** in Settings to remove all sample records without affecting real device media.

---

## Privacy & Offline Design

- **100% on-device processing** by default — zero mandatory accounts or logins.
- **No embedded API keys** — optional Gemini cloud language enhancement must go through a user-configured secure backend with explicit consent.
- Stores only `content://` media URIs rather than duplicating user photos.
- Respects Android 14+ Selected Photos (`READ_MEDIA_VISUAL_USER_SELECTED`), Photo Picker, and notification permission denial gracefully.
- Deleting analysis history preserves original device images.
