# Wateera · وَتيرة (v7.7.0)
### Personal Life OS for Android — Calm, Private, Tactile & Offline-First

> **⚠️ PROPRIETARY SOFTWARE — ALL RIGHTS RESERVED © 2026 ENG. YOUSSEF REDA**
> **⚠️ تنبيه هام: جميع الحقوق محفوظة بالكامل للمطور م. يوسف رضا. يُحظر تماماً استخدام التطبيق أو الكود المصدري أو نسخه أو تعديله أو إعادة توزيعه إلا عن طريق المطور مباشرةً وبإذن كتابي مسبق.**

---

## 🌿 Overview | نظرة عامة على التطبيق
**Wateera (وَتيرة)** is a native Android productivity and personal life-management platform built with **Kotlin, Jetpack Compose, Room, Hilt, DataStore, and WorkManager**. It unifies daily tasks, habits, calendar time-blocking, projects, goals, routines, a paper-textured notebook, multi-format exporting, optional personal finance, and encrypted/private Google Drive cloud backup into a single calm, bilingual (**Arabic RTL & English LTR**) workspace.

---

## 🎨 Visual Identity, Looks & Themes | الهوية البصرية والمظاهر
Wateera separates visual styling from core business logic through a dedicated `CompositionLocal` design system (`WateeraTheme`), allowing instant visual customization without affecting data or functionality:
- **5 Global App Looks (`مظهر وتصميم الواجهة`):**
  1. **Tactile Editorial** — Signature outlined cards (`1.4dp` ink border + tactile bottom lip shadow).
  2. **Paper Journal** — Warm parchment surfaces with subtle notebook paper lines across screens.
  3. **Soft Minimal** — Clean soft-elevated cards with smooth hairline borders and generous corners.
  4. **Neo-Glass Calm** — Frosted translucent surfaces with crisp accent outlines.
  5. **High-Contrast Crisp** — Bold borders and high-legibility typography for day & night clarity.
- **10 Curated Productivity Themes:** Inspired by Obsidian, Bear, Things 3, Catppuccin, Nord, Everforest, Rosé Pine, Tokyo Night, Solarized, and Dracula — each supporting **Light Mode**, **High-Contrast Dark Mode**, and **System Mode**.

---

## ✨ Motion & Transitions | الحركة والانتقالات
- **Branded Spring Launch (`WateeraSplashScreen`):** Spring-physics logo reveal, pulsing halo glow, staggered typography entrance, and smooth animated boot progress bar.
- **Fluid Screen Transitions (`WateeraNavHost`):** Smooth `fadeIn` + subtle horizontal slide transitions across all 14 screens, adapting automatically to Arabic RTL and English LTR directions.
- **Centered Dual-Orbital Processing Overlay (`WateeraProcessingOverlay`):** Symmetrical counter-rotating emerald & lilac orbital rings (`WateeraOrbitalLoader`) with a breathing center emblem and shimmer bar during Cloud Sync, File Exports, and Broadcast Publishing.

---

## 📱 Complete Screen & Module Map | خريطة الشاشات والوظائف (14 شاشة)

| Screen / Module | Key Capabilities |
|---|---|
| **1. Splash & Onboarding** | Branded animated boot + first-launch setup (Language, Theme, 10-Theme Swatches, Notification Permission, Google Sign-In or Offline mode). |
| **2. Today (Command Center)** | Daily Momentum hero card, dual Gregorian/Hijri date switcher, Quick Modules strip (`Focus`, `Notebook`, `Life Hub`), Priorities checklist, Today's schedule strip, Active Habits, built-in Pomodoro timer, and Continue cards. |
| **3. Calendar & Planning** | Day / Week / Month / Agenda views, Next Event hero card, conflict warnings, time-blocking slots, and tasks due on selected day. |
| **4. Insights & Reviews** | Weekly momentum overview, completion streaks, habit mastery, and life-area balance metrics. |
| **5. Focus (Execution Hub)** | Unified switcher for **Tasks** (Inbox, Today, Upcoming, Overdue, Completed), **Projects** (auto-progress), **Goals** (milestones), and **Routines** (resettable checklists). |
| **6. Paper Writing Studio (`Notebook`)** | Write on 5 native 60fps Canvas paper textures (**Ruled Paper**, **Dot Grid**, **Graph Grid**, **Vintage Scroll**, **Clean Sheet**) with `[[backlinks]]`, revision tracking, pinning, Resources library, and 1-tap note export. |
| **7. Multi-Format Export Studio** | Export individual notes or full workspace reports natively in **6 extensions**: `.pdf` (`PdfDocument`), `.md`, `.html`, `.txt`, `.csv` (UTF-8 BOM for Arabic Excel), and `.json` via Android `FileProvider`. |
| **8. Life Hub & Personal Finance** | Unified access to all modules plus an optional, private **Personal Finance** ledger with minor-unit arithmetic and CSV export. |
| **9. Quick Capture & Edit Item** | Tactile outlined dropdowns, localized priorities/areas/recurrence, due date editing, and Android `ACTION_SEND` share-to-capture support. |
| **10. Item Details** | Solid emerald hero card, subtasks checklist with colored icon tiles, 30-minute WorkManager reminders, duplicate/archive/trash actions, and properties table. |
| **11. Global Search** | Instant cross-module search across Tasks, Events, Habits, Projects, Goals, Notes, Resources, and Finance. |
| **12. Notifications & Admin Inbox** | Overdue/today task alerts with 1-tap Done/Snooze + persistent **Official Messages from Admin** inbox. |
| **13. Settings & Permissions Center** | Grouped `GENERAL`, `GOOGLE CLOUD SYNC` (Manual + Automatic 24h Drive AppData backup + live APK SHA-1 helper), `PERMISSIONS & NOTIFICATIONS` (Android 13–15 runtime permission, battery exemption, live test notification), `PREFERENCES`, and `SYSTEM` (Biometric Lock, In-App GitHub Updater, Admin Broadcast Studio). |
| **14. Trash & Archive + Smart Exit** | Soft-deleted Trash & Archive with restore/purge, plus a clean 2-button Smart Exit dialog displaying remaining tasks for today. |

---

## 🔒 Privacy & Security Architecture | الخصوصية والأمان
- **100% Offline-First:** All user data lives locally in Room (`wateera_lifeos_v3.db`) and Jetpack DataStore.
- **Private Free Cloud Backup:** Optional Google Sign-In backs up exclusively to each user's own hidden Google Drive `appDataFolder` — zero third-party database servers.
- **Zero Secrets in Repository:** All release signing keys, keystores, and tokens are strictly excluded via `.gitignore` and handled exclusively through encrypted GitHub Actions Secrets.

---

## 📂 Repository Documentation (`docs/`)
- [`docs/ARCHITECTURE_GUIDE.md`](docs/ARCHITECTURE_GUIDE.md) — Clean modular Android architecture overview
- [`docs/GOOGLE_DRIVE_SYNC_SETUP.md`](docs/GOOGLE_DRIVE_SYNC_SETUP.md) — OAuth 2.0 SHA-1 & Drive AppData setup
- [`docs/RELEASE_SIGNING_GUIDE.md`](docs/RELEASE_SIGNING_GUIDE.md) — GitHub Actions release signing workflow
- [`docs/ANTIGRAVITY_QA_TEST_PROMPT.md`](docs/ANTIGRAVITY_QA_TEST_PROMPT.md) — Automated cloud QA workflow

---

## ⚖️ Legal Notice & Official Support | الحقوق القانونية والدعم الفني

**Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.**
Unauthorized use, reproduction, modification, redistribution, or commercial exploitation of this application or repository without written permission from the developer is strictly prohibited.

**للدعم الفني أو الدعم المادي الاختياري أو طلب تطبيق / ميزة خاصة مباشرة مع المطور:**
- **المطور / Developer:** Eng. Youssef Reda (م. يوسف رضا)
- **الدعم المادي والواتساب (Support / Vodafone Cash / InstaPay / WhatsApp):** `+20 101 958 4594` (`01019584594`)
- **البريد الإلكتروني / Email:** `yousefzaky25@outlook.com`
