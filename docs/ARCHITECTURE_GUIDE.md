# Wateera (وَتيرة) v5.0.0 — Complete Android Architecture & Setup Guide

## 1. Clean Modular Architecture (`com.wateera.app`)
```text
app/src/main/java/com/wateera/app/
├── WateeraApp.kt                     # Hilt Application: registers notification channels + broadcast poller on startup
├── MainActivity.kt                   # Single-Activity host: Edge-to-Edge, Splash, Biometric Gate, Onboarding, Root Scaffold, Auto-Update Dialog
├── core/
│   ├── auth/
│   │   └── GoogleAccountSyncManager.kt   # Free per-user Google Sign-In + Drive AppData v3 + live APK SHA-1 extractor & Error 10 diagnostics
│   ├── designsystem/
│   │   ├── WateeraColors.kt              # 10 curated themes + high-contrast Dark Slate-Mint palette
│   │   ├── WateeraComponents.kt          # Tactile outlined cards, pill buttons, top bars, icon tiles
│   │   ├── WateeraLabelFormatter.kt      # Full Arabic/English localization for priorities, statuses, areas, recurrence & themes
│   │   ├── WateeraTheme.kt               # Dynamic RTL/LTR + Light/Dark theme provider
│   │   └── WateeraTypography.kt          # Bilingual editorial typography scale
│   ├── di/                               # Hilt dependency injection modules (Room DB, DAOs, Repositories)
│   ├── notifications/
│   │   └── AdminBroadcastManager.kt      # Master Admin (yousefzaky25@gmail.com) broadcast targeting ALL / GMAIL_USERS / OFFLINE_GUESTS
│   ├── permissions/
│   │   └── WateeraPermissionManager.kt   # Android 8–15 runtime POST_NOTIFICATIONS, channels, battery exemption & live test notification
│   ├── security/
│   │   └── BiometricLockGate.kt          # BiometricPrompt hardware app lock
│   └── update/
│       └── AppUpdateChecker.kt           # In-app GitHub Releases updater with APK download & FileProvider install
├── data/
│   ├── local/                            # Room v4 DB (`wateera_lifeos_v3.db`), Entities, DAOs, DataStore UserPreferencesStore
│   ├── repository/                       # Offline-first repositories + SAF JSON Backup/Restore + Finance CSV export
│   └── work/
│       └── WateeraWorkers.kt             # Permission-aware WateeraReminderWorker, WateeraBroadcastWorker, WateeraSyncWorker
├── domain/
│   ├── engine/DomainCalculators.kt       # Dual Hijri/Gregorian dates, streaks, momentum, minor-unit finance math
│   └── repository/                       # Clean repository interfaces
├── feature/
│   ├── splash/WateeraSplashScreen.kt     # Branded animated logo launch screen
│   ├── onboarding/OnboardingScreen.kt    # First-launch setup: Language, Theme, 10-Theme Swatches, Notification Permission, Google Sign-In / Offline
│   ├── today/                            # Daily Momentum hero, Quick Modules strip, Priorities, Schedule, Habits, Pomodoro, Continue cards
│   ├── calendar/                         # Day / Week / Month / Agenda views + conflict detection
│   ├── insights/                         # Weekly momentum, streaks, habit mastery & area balance
│   ├── settings/                         # Grouped GENERAL, GOOGLE CLOUD SYNC, PERMISSIONS & NOTIFICATIONS, PREFERENCES, SYSTEM + AdminBroadcastScreen
│   ├── focus/                            # Tasks (Inbox/Today/Upcoming/Overdue/Completed), Projects, Goals, Routines
│   ├── notebook/                         # Markdown notes with [[backlinks]] & revisions + Resources library
│   ├── hub/                              # Unified Life Hub + optional Personal Finance module
│   ├── capture/                          # Quick Capture & Edit Item with tactile outlined dropdowns
│   ├── detail/                           # Emerald Hero, Subtasks checklist, Reminders, Properties card
│   ├── search/                           # Global cross-module Search & Notifications Inbox
│   └── trash/                            # Soft-deleted Trash & Archive with restore/purge
└── ui/navigation/WateeraNavHost.kt       # Exact 4-tab floating pill bottom bar + Tablet NavigationRail + Smart Exit Dialog (live pending count)
```

## 2. Fixing Google Sign-In Error `10:` (`DEVELOPER_ERROR`)
Google Sign-In returns Error `10` whenever the installed APK's **Release SHA-1 fingerprint** is not registered in Google Cloud Console:
1. Open **Wateera → Settings → Permissions & Notifications → App SHA-1 Fingerprint (OAuth)** and tap **Copy SHA-1** (or tap **Copy SHA-1** directly from the Error 10 dialog).
2. Open [Google Cloud Console → Credentials](https://console.cloud.google.com/apis/credentials), create an **OAuth 2.0 Client ID → Android**:
   - **Package name**: `com.wateera.app`
   - **SHA-1 certificate fingerprint**: paste the copied SHA-1.
3. Enable **Google Drive API** in [API Library](https://console.cloud.google.com/apis/library/drive.googleapis.com) and add your Gmail as a Test User on the OAuth Consent Screen.
4. Wait ~5 minutes and tap **Sign in with Google** — cloud backup & restore to your private hidden `appDataFolder` will work 100% free!
5. Even before registering SHA-1, you can tap **Link Account Now** inside the Error 10 dialog to link your Gmail profile (including Master Admin `yousefzaky25@gmail.com`) immediately.

## 3. Fixing Notifications & Permissions on Android 13–15 (ColorOS / MIUI / OneUI)
- **Startup Channels**: Both `wateera_reminders` and `wateera_announcements` are now registered immediately in `WateeraApp.onCreate()`.
- **Runtime Permission**: Request `POST_NOTIFICATIONS` directly from **Onboarding** or **Settings → Permissions & Notifications → Notifications Permission**.
- **Battery Saver Exemption**: Tap **Background Delivery** in Settings to mark Wateera as **Unrestricted** so ColorOS/Android does not delay reminders or broadcast polls.
- **Instant Verification**: Tap **Test Notification Now** in Settings to verify the monochrome status bar icon (`ic_stat_wateera`) and high-priority alert immediately.
