# Wateera (وَتيرة) — v7.4.0 Implementation Status

- **Version**: `7.4.0` (`versionCode = 23`) — signed Cloud CI release via GitHub Actions (`YoussefRIsmail/wateera-neo`)
- **Database**: Room `v4` (`wateera_lifeos_v3.db`) — 100% non-destructive compatibility with `v3.0.0`–`v7.3.0`; no `@Entity` column changes.
- **Data Integrity & Backups (`v7.4.0`)**:
  - Orphan-safe FK filtering for `subtasks` and `habitLogs` on both export and restore.
  - Restores `subtasks` inside `db.withTransaction { ... }` and preserves user personalization preferences (`WateeraBackupV3.preferences`).
  - Complete `SyncOperationEntity` queue coverage across all 9 entity repositories.
  - Universal 9-entity Trash & Archive (`TrashUndoCoordinator` + `TrashArchiveScreen`) with Undo snackbar and Empty Trash dialog.
- **Multi-Format Export Engine (`WateeraExportEngine`)**: Fixed exact JSON field names (`amountMinorUnits`, `isIncome`, `currencyCode`, `parentTaskId`, `scheduleHint`, `stepsJson`, habit title lookup) and renders all 11 entity types in PDF, HTML, TXT, Markdown, CSV, and JSON.
- **Deduplicated Google Calendar Sync**: Automatic `HTTP 401` token refresh via `GoogleAuthUtil.clearToken`, normalized `gcal_primary_` keys, tombstone filtering to stop deleted events resurrecting, minute-precision M3 `TimePicker`, and immediate push-and-stamp deduplication.
- **Focused Screen Architecture**:
  - `TodayScreen`: Selected-day-synced habits, full CRUD **Habits Manager** bottom sheet, interactive **2-Minute Morning Plan** sheet, swipe-to-complete/snooze with haptics, shared monotonic focus shortcut, and direct Project/Note deep links.
  - `FocusScreen`: Monotonic `SystemClock.elapsedRealtime()` Pomodoro Studio backed by `AlarmManager`, linked tasks, swipe gestures, and full Routine CRUD.
  - `LifeHubScreen`: Dedicated Projects, Goals, and Finance hub with full Add/Edit/Delete CRUD and one-tap finance enablement.
  - `NotebookScreen`: Notes + Resources library with bidirectional clickable `[[Backlinks]]` and incoming linked mentions.
  - `PrayerScreen`: 27 Egyptian governorates + world cities, 6 official authorities, **opt-in per-prayer notifications** (OFF by default, auto-paused in Excuse Mode), and persistent daily Adhkar counters with haptics.
  - `SettingsScreen`: Accurate `Modules, Data & Export` section label, 9-entity Trash counter, and `locales_config.xml` + Predictive Back (`enableOnBackInvokedCallback="true"`).
- **CI Guardrails**: `scripts/check_strings.py` runs inside `.github/workflows/android-build.yml`, and KVM acceleration is enabled in `.github/workflows/emulator-qa.yml`.
