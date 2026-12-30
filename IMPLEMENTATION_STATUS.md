# Wateera (وَتيرة) — Implementation Status (`v1.1.0`)

> **Build Rule:** All builds & unit tests run ONLY on GitHub Actions (`.github/workflows/android-build.yml`). Do NOT run local Gradle commands.

## Completed in v1.1.0 Audit & Enhancement Pass
- [x] **100% Bilingual Parity (`values/` + `values-ar/`):** Eliminated all hardcoded English strings in `TodayScreen`, `CalendarScreen`, `InsightsScreen`, `ItemDetailScreen`, and `SettingsScreen`
- [x] **Real Multi-Module Quick Capture:** Routes `TASK`, `HABIT`, `EVENT`, `NOTE`, and `PROJECT` directly to their respective Room tables (fixes single-table bug)
- [x] **LifeOS Hub (`LifeHubScreen.kt`):** Full Notebook with `[[backlinks]]` extraction, Projects with interactive progress tracking, and Optional Private Finance Ledger in `Long` minor units
- [x] **Biometric App Lock (`BiometricLockGate.kt`):** Real `BiometricPrompt` + Device Credential unlock gate in `MainActivity.kt`
- [x] **Dual Hijri & Gregorian Date (`HijrahDate`):** Live localized Hijri + Gregorian date pill in `TodayScreen`
- [x] **Interactive Calendar Day Filter & Share Event:** Tapping any day in the 7-day strip filters time blocks & schedule; Share Event opens Android Share Sheet
- [x] **Item Details Enhancements:** Real formatted due dates, Android Share Sheet, Add Subtask dialog, Soft-Delete to Trash + Undo Snackbar
- [x] **Settings Enhancements:** Display Name editor, JSON Backup Export via Share Sheet, live Room entity counts, Privacy Policy dialog
- [x] **Expanded Unit Tests:** Minor-unit finance, completion %, `[[backlinks]]`, localized hours, and dual Hijri/Gregorian date tests
- [x] **Proprietary Ownership Preserved:** `LICENSE`, `NOTICE`, `OWNERSHIP.md`, and `README.md` preserved verbatim
