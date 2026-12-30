# Wateera (وَتيرة) — Complete UI/UX Design Outline & Visual System

> **Visual Direction:** Tactile Outlined Mint-Editorial ("Soft Neo-Brutalist Calm")  
> **Inspired by:** Attached Rapid UI Concepts (7 Core Screens) + Wateera Brand Mark (`1000954730.png`)  
> **Platforms:** Android Native (Jetpack Compose + Material 3), Phone-first + Tablet Adaptive  
> **Localization:** Bilingual First-Class **Arabic (RTL default)** & **English (LTR)** + Dual Gregorian/Hijri Calendar

---

## 1. Visual Identity & Core Aesthetic Rules

The visual language blends **calm productivity** with **tactile neo-editorial precision**:

1. **Crisp Ink Outlines (`1.25dp` – `1.5dp`):** Every card, input field, search bar, badge pill, action button, and the floating bottom navigation bar is framed with a crisp dark ink border (`#122422` in Light / `#2D4A45` in Dark).
2. **Tactile Bottom Lip Shadow (`2dp` – `3dp`):** Primary cards, hero containers, and floating bars cast a subtle solid bottom-offset border/shadow (`2.5dp` vertical offset, zero blurry muddy elevation) giving a printed-card tactile feel.
3. **Calm Mint-Tinted Canvas:** Instead of stark sterile `#FFFFFF` backgrounds, screens rest on a whisper-soft mint canvas (`#F3FAF8`), allowing pure white `#FFFFFF` cards and deep emerald `#0D7A6E` hero cards to pop with zero visual fatigue.
4. **Tri-Color Semantic Accents:**
   - **Deep Emerald Teal (`#0D7A6E`)** → Primary brand actions, active navigation capsule, habit streak hero, deep work series, detail headers.
   - **Soft Lilac / Violet (`#E9D5FF` fill / `#7E22CE` ink)** → Task completion KPIs, priority count badges, countdown pills (`Starts in 35m`), routine chart series, learning/reading tiles.
   - **Fresh Lime / Chartreuse (`#D9F99D` fill / `#3F6212` ink)** → Positive growth deltas (`+18%`, `+5%`), wellness/walk tiles, rest chart series, RTL/system indicators.
5. **Title Accent Underline:** Top-level screen titles (`Calendar`, `Insights`, `Settings`) feature a compact `26dp × 3.5dp` rounded accent bar directly beneath the headline.
6. **App Icon Harmony:** Derived from the Wateera wave-and-sun mark (Deep Ocean Teal `#125B6B`, Cream Wave `#F5E6C4`, Golden Sun `#E8BC5D`), supporting Android 13+ monochrome themed icons.

---

## 2. Design Tokens (Color, Typography, Shape & Spacing)

### 2.1 Color System

| Semantic Token | Light Mode Hex | Dark Mode Hex | Usage |
| :--- | :--- | :--- | :--- |
| `CanvasBg` | `#F3FAF8` | `#0C1514` | Main screen scaffold background |
| `SurfaceCard` | `#FFFFFF` | `#142220` | Standard cards, lists, inputs, bottom nav |
| `SurfaceMintTint` | `#EAF7F3` | `#1A2D2A` | Hero momentum & next-event card surfaces |
| `InkOutline` | `#122422` | `#2E4A45` | `1.5dp` card borders, pill outlines, bottom lip |
| `PrimaryEmerald` | `#0D7A6E` | `#2DD4BF` | Primary CTA pills, active nav capsule, hero banners |
| `OnPrimaryEmerald` | `#FFFFFF` | `#082420` | Text/icons inside emerald surfaces |
| `SecondaryLilac` | `#F1E4FF` | `#2E1E42` | Task completion card, routine badges, time pills |
| `OnSecondaryLilac` | `#6B21A8` | `#DFB8FF` | Text/icons inside lilac surfaces |
| `TertiaryLime` | `#DCFCE7` / `#E3F9A8` | `#223618` | Positive delta chips (`+18%`), wellness tiles |
| `OnTertiaryLime` | `#365314` | `#BEF264` | Text/icons inside lime surfaces |
| `TextPrimary` | `#10201E` | `#EEF6F4` | Headlines, titles, primary body text |
| `TextSecondary` | `#526865` | `#9BB2AE` | Subtitles, timestamps, helper captions |
| `DividerSubtle` | `#D7E6E2` | `#233834` | Hairline separators inside grouped cards |
| `BrandGold` | `#E8BC5D` | `#F3C969` | Streak stars, trophy highlights, peak chart dot |
| `DangerMuted` | `#C24141` | `#F87171` | Destructive actions, overdue warnings |

### 2.2 Typography Scale (Arabic RTL + English LTR)

- **Arabic Font Family:** `Cairo` or `Noto Sans Arabic` (bundled locally in `res/font/` — zero CDN dependency, clean diacritics, zero clipping).
- **Latin Font Family:** `Plus Jakarta Sans` / `Inter` (geometric, matches the bold headings in the screenshots).
- **Tabular Numerals (`tnum`):** Enforced on KPI numbers (`14 Days`, `92%`), streak counts, calendar times, and finance amounts.
- **No Negative Arabic Letter-Spacing:** `letterSpacing = 0.sp` for Arabic scripts so connected Arabic letters never break or split across lines (`maxLines = 1, softWrap = false` for brand titles).

| Style Role | Size / Line Height | Weight | Usage |
| :--- | :--- | :--- | :--- |
| `DisplayKPI` | `32sp / 38sp` | ExtraBold (800) | `14 Days`, `92%` in Insights KPI cards |
| `ScreenTitle` | `24sp / 30sp` | ExtraBold (800) | `Calendar`, `Insights`, `Settings` headers |
| `HeroHeadline` | `20sp / 26sp` | Bold (700) | Momentum summary, Next Event title, Item Detail header |
| `SectionHeader` | `16sp / 22sp` | Bold (700) | `Today Priorities`, `Active Habits`, `Upcoming Schedule` |
| `CardTitle` | `14.5sp / 20sp` | SemiBold (600) | Task titles, habit names, setting labels |
| `BodyRegular` | `13.5sp / 19sp` | Regular (400) | Notes, descriptions, metadata values |
| `LabelPill` | `11.5sp / 14sp` | Bold (700) | `DAILY MOMENTUM`, `NEXT EVENT`, `+18%`, `GENERAL` |
| `Caption` | `11.5sp / 15sp` | Medium (500) | Subtitles, streak info, input helper text |

### 2.3 Spacing, Radii & Border System

- **Spacing Grid:** Strict `8dp` rhythm (`4dp` micro, `8dp` tight, `12dp` inner card gap, `16dp` screen horizontal margin, `20dp` section gap).
- **Corner Radii:**
  - Hero & Grouped Cards: `20dp`
  - Standard List Row Cards & Inputs: `14dp` – `16dp`
  - Colored Icon Tiles (`40dp × 40dp`): `12dp`
  - Pills, Badges, CTA Buttons, Search Bar, Floating Bottom Nav: `100dp` (CircleShape / Full Pill)
- **Touch Targets:** Minimum `48dp × 48dp` for every interactive control (checkboxes, icon buttons, nav tabs).

---

## 3. Reusable Component Library (`WateeraComponents.kt`)

1. **`WateeraOutlinedCard`**: Container with `1.5dp` ink border, `2.5dp` solid bottom offset shadow lip, configurable fill (`SurfaceCard`, `SurfaceMintTint`, `PrimaryEmerald`, `SecondaryLilac`).
2. **`WateeraPillButton`**: Full-pill CTA button (`PrimaryEmerald` solid or `SurfaceCard` outlined) with trailing/leading directional arrow that mirrors automatically in RTL.
3. **`WateeraIconCircleButton`**: `38dp` circular outlined button used in top bars (`Search`, `Notifications`, `Back`, `Favorite`, `Share`, `Edit`).
4. **`WateeraSectionHeader`**: Row with bold section title + optional lilac circular count pill (`3`) + optional trailing outlined pill action (`See all >`, `Manage >`).
5. **`WateeraColoredIconTile`**: `40dp × 40dp` rounded square (`12dp`) with `1.25dp` ink border and semantic tint fill (Emerald / Lilac / Lime) for habits, subtasks, and settings rows.
6. **`WateeraPillBadge`**: Compact capsule tag (`DAILY MOMENTUM`, `NEXT EVENT`, `Starts in 35m`, `+18%`, `GENERAL`, `PREFERENCES`, `SYSTEM`).
7. **`WateeraOutlinedField`**: Outlined text field and dropdown selector with top label, crisp `1.25dp` border, rounded `14dp` corners, and subtle helper caption underneath.
8. **`WateeraFloatingBottomBar`**: Floating pill bottom bar (`height = 68dp`, `16dp` horizontal margin, `12dp` bottom padding, `1.5dp` ink outline + `3dp` bottom shadow lip) housing 4 primary destinations (`Today`, `Calendar`, `Insights`, `Settings`) with an active Emerald capsule indicator.

---

## 4. Screen-by-Screen Blueprint (7 Core Screens + LifeOS Modules)

### Screen 1: `Today` (اليوم — Personal Command Center)
- **Top Bar:** Circular user avatar + stacked greeting (`صباح الخير` / `Good morning` + User Name) + Search & Notification circle buttons + Quick Capture `+` action.
- **Daily Momentum Hero Card (`SurfaceMintTint`):**
  - Top row: `DAILY MOMENTUM` outlined pill + Emerald circular trophy icon.
  - Headline: `"17 of 21 habits and tasks on track"` (computed live from Room).
  - Meta lines: `"Where and when, in one line"` + `"Streak: 12 days active"`.
  - Action: Emerald pill CTA `"Review day →"` + compact LifeOS Module Strip (Projects, Goals, Notebook, Resources, Finance-if-enabled).
- **Search & Filter Row:** Outlined pill search bar (`Search tasks, habits, and notes`) + Emerald filter icon button with active filter badge.
- **Today Priorities (`3`):** Outlined task cards with tactile checkbox, title, `LifeArea · Priority / Due Time`, trailing chevron `>`. Tap opens `Item Details`.
- **Active Habits (`3`):** Outlined habit cards with semantic colored square icon tile (Emerald / Lilac / Lime), title, `Weekly target · Streak`, one-tap check-in + chevron `>`.

### Screen 2: `Calendar` (التقويم والتخطيط الزمني)
- **Header:** Bold `Calendar` title with accent underline + Gregorian/Hijri date chip + Search & Bell buttons.
- **Next Event Hero Card (`SurfaceMintTint`):** `NEXT EVENT` pill + Emerald clock badge + bold event title + room/location + Lilac `Starts in 35m` pill + Emerald `Join Meeting →` CTA.
- **Interactive Weekly Time-Block Grid:**
  - 7-day strip (`Mon 28` … `Sun 3`) with selected day inside an Emerald circle.
  - Hourly grid (`8 am` – `6 pm`) rendering color-coded outlined time-block pills (Emerald = Work/Engineering, Lilac = Routine/Design, Lime = Personal/Health).
- **Upcoming Schedule Card:** Single grouped outlined card listing upcoming events with colored indicator dots, title, category/team, and time + duration + location.

### Screen 3: `Insights` (الإحصائيات والمراجعة)
- **Header:** Bold `Insights` title with accent underline + Search & Bell buttons.
- **Time-Range Segmented Pills:** `This Week` (active Emerald) | `This Month` | `This Year`.
- **2-Column KPI Bento Row:**
  - **Habit Streak Card (Deep Emerald):** Icon badge + `+18%` lime delta pill, `14 Days` display metric, `vs last month`, and custom Compose Canvas smooth sparkline.
  - **Task Completion Card (Soft Lilac):** Icon badge + `+5%` lime delta pill, `92%` display metric, `vs last week`, and custom Compose Canvas smooth sparkline.
- **Weekly Productivity Balance Card (`SurfaceCard`):** Header + date-range pill selector + custom Compose Canvas multi-series smooth area/line chart (`Deep Work` Emerald, `Routine` Lilac, `Rest` Lime) with highlighted peak day pill (`Sat`) & star marker + legend chips.
- **Active Habits and Routines Summary Card:** Grouped outlined card listing active routines/habits, life area subtitle, current streak, and target progress.

### Screen 4: `Item Details` (تفاصيل العنصر — Full Arabic RTL & English LTR)
- **Top Bar:** Back circle button + `Item Details / تفاصيل العنصر` + Search & Bell.
- **Deep Emerald Hero Header Card:**
  - Action circles row: Favorite (`★`), Share, Edit (`✎` → navigates to `Edit Item`).
  - Large bold white title (`مراجعة هيكل قاعدة البيانات المحلية وتعديل المخططات`).
  - Translucent pill badge showing module & priority (`المشاريع والمهام · أولوية عالية`).
- **Subtasks / Linked Steps Stack:** Individual outlined cards with semantic colored icon tiles (Emerald / Lilac / Lime), subtask title, brief note, interactive completion toggle, and chevron.
- **Properties Table Card (`خصائص المهمة والمشروع`):** Grouped outlined key-value card with hairline dividers displaying Due Date (Gregorian + optional Hijri), Recurrence, Reminder, Status, Life Area, and Location.

### Screen 5: `Quick Capture` (الإضافة السريعة الموحدة)
- **Header:** Back button + `Quick Capture` + Search & Bell + bold subtitle `New Quick Capture Item`.
- **Unified Capture Form:**
  - `Item Title` outlined input + helper caption.
  - `Module Type` outlined dropdown (`Tasks`, `Habits`, `Events`, `Projects`, `Goals`, `Notes`, `Resources`, `Finance [if enabled]`) — preserves typed text when switching types!
  - `Priority Level` outlined dropdown (`Urgent`, `High`, `Medium`, `Low`, `None`).
  - `Detailed Notes` multi-line outlined box + helper caption.
- **Sticky Bottom Action Bar:** Outlined `Discard` pill + Solid Emerald `Save Capture` pill.

### Screen 6: `Edit Item` (تعديل العنصر)
- **Header:** Back button + `Edit Item / تعديل العنصر` + Search & Bell.
- **Full Localized Edit Form:**
  - `العنوان / Title`
  - `الأولوية / Priority`
  - `تاريخ الاستحقاق / Due Date` (Gregorian & Hijri picker note)
  - `الوصف والملاحظات / Notes & Details`
  - Linked subtasks / life area selector.
- **Bottom Action Row:** Outlined `إلغاء / Cancel` pill + Solid Emerald `حفظ التعديل / Save Changes` pill.

### Screen 7: `Settings` (الإعدادات والتخصيص)
- **Header:** Bold `Settings` title with accent underline + Search & Bell.
- **Grouped Outlined Cards with Dark Pill Section Headers:**
  - **`GENERAL` (عام):** Language (`العربية` / `English`), Theme (`System` / `Light` / `Dark`), Accent Color (`Emerald`, `Nile Gold`, `Lilac Calm`), Optional Modules toggle (Personal Finance, Hijri Calendar).
  - **`PREFERENCES` (التفضيلات):** Calendar Display (`Hijri & Gregorian`), Notification Preferences (`Enabled` + quiet hours), Cloud Sync (`Local-first` / Google Account Sync status).
  - **`SYSTEM` (النظام):** App Lock (`BiometricPrompt` toggle switch), Storage Usage (`Local Room DB + Backup/Export JSON/CSV`), Privacy Policy (`Local-first · Wi-Fi only`).

### Expanded LifeOS Modules (Accessible from Today Hub & Quick Capture)
All LifeOS modules from `LIFEOS_AI_Android_Build_Instructions` share the exact same Tactile Outlined visual tokens:
- **Life Areas:** Personal, Work, Health & Fitness, Learning, Home, Finance, Relationships, Custom.
- **Projects & Milestones:** Automatic progress calculation from linked tasks, health status, board/list toggle.
- **Goals:** Outcome, numeric, and habit-linked goals with transparent progress.
- **Routines:** Ordered reusable checklists with optional step durations.
- **Notebook & Resources:** Offline Markdown notes with `[[backlinks]]`, revision history, and Android Share Sheet target.
- **Optional Personal Finance:** Disabled by default; stores amounts strictly in `Long` minor units (e.g., piasters/cents) with wallets, budgets, and CSV export.
- **Archive & Trash:** Soft delete with `deletedAt` tombstones and 30-day recovery window.
