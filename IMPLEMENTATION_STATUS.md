# Wateera (وَتيرة) — Implementation Status & Build Checklist

> **Build Rule:** All builds & tests run ONLY on GitHub Actions (`.github/workflows/android-build.yml`). Do NOT run local Gradle commands.

## Completed in Initial Scaffold (v1.0.0-alpha)
- [x] Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`, AGP 8.7.3, Kotlin 2.0.21, JDK 17)
- [x] GitHub Actions CI workflow (`.github/workflows/android-build.yml`) for Debug APK, Release APK, and Unit Tests
- [x] AntiGravity credit-saving guardrails (`.antigravityrules`, `AGENTS.md`, `ANTIGRAVITY_INSTRUCTIONS.md`)
- [x] Complete Tactile Outlined Mint-Emerald Design System (`DESIGN_OUTLINE.md` + `core/designsystem/`)
- [x] Launcher icon generated from `1000954730.png` across all Android mipmap densities (`mdpi`–`xxxhdpi`)
- [x] Bilingual localization (`res/values/strings.xml` + `res/values-ar/strings.xml`) with automatic RTL/LTR switching
- [x] Room offline-first database (`TaskEntity`, `SubtaskEntity`, `HabitEntity`, `HabitLogEntity`, `CalendarEventEntity`, `NoteEntity`, `ProjectEntity`, `GoalEntity`, `FinanceTransactionEntity` in minor units)
- [x] DataStore preferences (`Language`, `Theme`, `Accent`, `HijriDisplay`, `BiometricLock`, `FinanceEnabled`, `CloudSyncEnabled`)
- [x] All 7 primary screens matching the UI design screenshots (`Today`, `Calendar`, `Insights`, `ItemDetail`, `QuickCapture`, `EditItem`, `Settings`) + `LifeHub`
- [x] Unit tests for domain calculations (`MinorUnitFinanceTest`, `StreakAndProgressTest`)

## Next Phases for AntiGravity (Incremental via GitHub Actions)
- [ ] **Phase 2:** Recurrence engine (RRULE daily/weekly/monthly) + WorkManager exact/inexact reminders + BootReceiver rescheduler
- [ ] **Phase 3:** Full Projects Board, Goals Milestones timeline, and Routine step timer
- [ ] **Phase 4:** Rich Markdown Notebook editor with `[[backlinks]]`, revision history, and Android Share Sheet target
- [ ] **Phase 5:** Complete Personal Finance ledger screens (wallets, monthly budgets, CSV import/export)
- [ ] **Phase 6:** Encrypted local JSON backup (SAF) + optional Firebase/Drive cloud sync worker
- [ ] **Phase 7:** Glance Home-Screen Widgets + BiometricPrompt unlock gate + Tablet 2-pane adaptive layout
