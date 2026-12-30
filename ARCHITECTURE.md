# Wateera (وَتيرة) — Technical Architecture

## 1. Stack & Principles
- **Language & UI:** 100% Kotlin 2.0.21, Jetpack Compose, Material 3, Navigation Compose 2.8.5.
- **Local Persistence (Offline-First):** Room 2.6.1 (SQLite) with indexed tables, foreign keys, soft-delete tombstones (`deletedAt`), and transactional writes (`withTransaction`).
- **Preferences:** Jetpack DataStore (Preferences) for Language, Theme, Accent Preset, Hijri Toggle, Biometric Lock, and Optional Finance toggle.
- **DI & Background:** Hilt 2.52 + WorkManager 2.10.0 (background sync queue & reminder rescheduling).
- **Security:** Optional `BiometricPrompt` app lock, HTTPS-only remote endpoints, zero secrets committed to Git.

## 2. Package Structure (`com.wateera.app`)
```text
app/src/main/java/com/wateera/app/
├── WateeraApp.kt                     # Hilt Application entry point
├── MainActivity.kt                   # Edge-to-edge host, RTL & Theme observer
├── core/
│   ├── designsystem/
│   │   ├── WateeraColors.kt          # Light & Dark semantic color tokens
│   │   ├── WateeraTypography.kt      # Bilingual Arabic/Latin type scale (tnum, safe RTL)
│   │   ├── WateeraTheme.kt           # Remembered Material 3 theme & CompositionLocals
│   │   └── WateeraComponents.kt      # Tactile Outlined cards, pills, badges, bottom nav
│   ├── database/
│   │   ├── WateeraEntities.kt        # Normalized Room entities + Sync & Tombstone fields
│   │   ├── WateeraDao.kt             # Reactive Flow DAOs + transactional helpers
│   │   └── WateeraDatabase.kt        # Room DB + initial seed/template helper
│   ├── datastore/
│   │   └── UserPreferencesStore.kt   # DataStore for language, theme, modules, biometric
│   ├── di/
│   │   └── AppModule.kt              # Hilt providers for Room, DAOs, DataStore, Repository
│   └── util/
│       └── DateLocaleUtils.kt        # Safe UTC/LocalDate helpers + Hijri/Gregorian formatting
├── data/
│   └── repository/
│       └── WateeraRepository.kt      # Offline-first single source of truth + sync queue hooks
└── ui/
    ├── navigation/
    │   └── WateeraNavHost.kt         # 4-tab floating pill nav + detail/capture/edit routes
    ├── viewmodel/
    │   └── WateeraViewModel.kt       # Unidirectional StateFlow UI state + intent handlers
    └── screens/
        ├── TodayScreen.kt            # Screen 1: Daily Momentum, Search, Priorities, Habits
        ├── CalendarScreen.kt         # Screen 2: Next Event, Weekly Time-Block Grid, Schedule
        ├── InsightsScreen.kt         # Screen 3: KPI Bento Cards, Productivity Chart, Streaks
        ├── ItemDetailScreen.kt       # Screen 4: Emerald Hero, Subtasks, Metadata Table
        ├── QuickCaptureScreen.kt     # Screen 5: Unified Quick Capture across all modules
        ├── EditItemScreen.kt         # Screen 6: Full Edit Form (RTL/LTR)
        ├── SettingsScreen.kt         # Screen 7: General, Preferences, System (Biometric/Sync)
        └── LifeHubScreen.kt          # Projects, Goals, Notebook, Resources, Optional Finance
```

## 3. Sync & Conflict Strategy (Phase 6 Ready)
Every core entity carries `id (UUID)`, `updatedAtUtc`, `deletedAtUtc`, `revision`, and `syncState` (`LOCAL_ONLY`, `PENDING_UPLOAD`, `SYNCED`, `CONFLICT`). Cloud provider adapters (Firebase Firestore / Google Drive encrypted backup) plug cleanly behind `WateeraRepository` without touching UI or Room schemas.
