# Wateera (وَتيرة) — Full Clean-Architecture Rebuild (`v2.0.0`)

> **Build Rule:** All builds & unit tests run ONLY on GitHub Actions (`.github/workflows/android-build.yml`). Zero local Gradle execution.

## Rebuilt Architecture (`v2.0.0` / `versionCode = 3`)
- [x] **Preserved Fundamentals:** `LICENSE`, `NOTICE`, `OWNERSHIP.md`, `README.md`, `SECURITY.md`, `.antigravityrules`, `AGENTS.md`, GitHub Actions Release + Secret Guard CI, Tactile Outlined Mint-Emerald Design System, launcher icons
- [x] **Normalized Room v3 Schema (11 Tables, 6 Dedicated DAOs):** `Task`, `Subtask`, `Habit`, `HabitLog`, `CalendarEvent`, `Project`, `Goal`, `Routine`, `Note`, `Resource`, `FinanceTransaction`
- [x] **Pure Domain Layer (`domain/`):** `RecurrenceEngine` (auto-schedules next occurrence on complete), `ConflictDetector` (calendar overlap detection), `StreakAndAnalyticsEngine` (live streaks & 7-day charts from `HabitLogEntity`), `DomainCalculators` (`HijrahDate`, `[[backlinks]]`, integer minor units)
- [x] **Android Integrations:** `BiometricLockGate` (`BiometricPrompt`), `WateeraReminderWorker` (WorkManager notifications), Android Share Sheet (`ACTION_SEND`) saving directly into Resources/Notes
- [x] **9 Full Bilingual Screens (`feature/`):** `Today`, `Calendar`, `Insights`, `ItemDetail`, `QuickCapture`, `EditItem`, `LifeHub` (6 tabs: Notebook, Projects, Goals, Routines, Resources, Finance), `Trash & Recovery`, and `Settings` (with full JSON Backup Export)
- [x] **Unit Test Suite:** `DomainEnginesTest` covering Recurrence, Conflict Detection, Streaks/Analytics, Minor Units, Backlinks, and Hijri Date
