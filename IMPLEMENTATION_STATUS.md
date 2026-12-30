# Wateera (وَتيرة) — Clean Architecture (`v3.0.0` / `versionCode = 4`)

> **Build Rule:** All builds & unit tests run ONLY on GitHub Actions (`.github/workflows/android-build.yml`). Zero local Gradle execution.

## Completed in `v3.0.0`
- [x] **Preserved Fundamentals & Signing Continuity:** Same repository (`YoussefRIsmail/wateera-neo`) and all 4 GitHub signing secrets preserved so `v3.0.0` installs directly over `v2.0.0`. `LICENSE`, `NOTICE`, `OWNERSHIP.md`, `SECURITY.md`, and `secret-scan.yml` retained.
- [x] **Clean Architecture Layering:**
  - `domain/engine/`: Pure Kotlin rules (`RecurrenceEngine`, `ConflictDetector`, `StreakAndAnalyticsEngine`, `DomainCalculators`).
  - `domain/repository/`: 7 backend-agnostic repository interfaces.
  - `data/local/`: Room v4 (`wateera_lifeos_v3.db`, 12 tables including `SyncOperationEntity`, 7 DAOs, `exportSchema = true`, **no** `.fallbackToDestructiveMigration()`).
  - `data/repository/`: Transactional Room implementations (`RepositoryImpls.kt`) with safe CSV export & SAF JSON backup/restore.
  - `data/work/`: `WateeraReminderWorker` and `WateeraSyncWorker`.
  - `feature/`: 7 dedicated Hilt ViewModels (`AppShellViewModel`, `TodayViewModel`, `CalendarViewModel`, `InsightsViewModel`, `LifeHubViewModel`, `ItemDetailViewModel`, `SettingsViewModel`) + 10 full bilingual screens.
- [x] **In-App GitHub Releases Auto-Updater (`AppUpdateChecker.kt`):** Auto-check on launch (toggleable, silent offline), manual check row in Settings (`SYSTEM`), download progress bar, `FileProvider` install intent, browser fallback, and semantic version unit test.
- [x] **Static Fixes Applied:** Fixed CSV quote escaping/newlines in `RepositoryImpls.kt` and share-intent newlines in `CalendarScreen.kt` and `ItemDetailScreen.kt`.
- [x] **100% Bilingual Parity:** `164` EN keys = `164` AR keys (`0` missing).
