# ==============================================================================
# WATEERA (وَتيرة) — MANDATORY ANTIGRAVITY EXECUTION & CREDIT-SAVING RULES
# ==============================================================================

## 1. STRICT NO-LOCAL-BUILD POLICY (CREDIT & RAM PROTECTION)
- **NEVER** execute `./gradlew`, `gradlew.bat`, `gradle`, `assembleDebug`, `assembleRelease`,
  `bundleRelease`, `testDebugUnitTest`, `lint`, or ANY local Gradle/Android SDK build command
  inside AntiGravity or on the local machine.
- **WHY:** Local Gradle builds burn massive AntiGravity agent credits/tokens and overload
  low-RAM Windows machines.
- **MANDATORY BUILD CHANNEL:** ALL compilation, Kotlin/KSP checks, unit tests, and APK/AAB
  packaging MUST run **exclusively on GitHub Actions** via `.github/workflows/android-build.yml`.
- **YOUR WORKFLOW AS ANTIGRAVITY:**
  1. Read & inspect only the specific files needed for the requested task.
  2. Apply clean, complete, syntactically verified Kotlin/XML/Gradle edits directly.
  3. Perform static code review (check imports, package names, Compose state, Room `@Index`,
     string resources in both `values/` and `values-ar/`, and Material 3 tokens).
  4. Update `IMPLEMENTATION_STATUS.md` if a milestone or feature changed.
  5. Stop and instruct the user to push to GitHub (or run `git add / commit / push` ONLY if
     explicitly asked) so GitHub Actions builds and uploads the APK artifact.
  6. If a GitHub Actions build fails, the user will paste the error log; fix ONLY the reported
     errors without running local Gradle.

## 2. ARCHITECTURE & QUALITY INVARIANTS
- Native Android only: Kotlin 2.0+, Jetpack Compose, Material 3, Room, Hilt, DataStore, WorkManager.
- Offline-first: Room is the single source of truth. Every feature must work 100% offline.
- Use `collectAsStateWithLifecycle()` — NEVER root-level `collectAsState()` on high-frequency flows.
- Wrap multi-step Room writes in `withTransaction {}` and index `deletedAt`, `dueEpochDay`, `moduleType`.
- Store money/finance amounts as `Long` minor units (never `Double`/`Float`).
- Arabic (RTL) is a first-class language alongside English (LTR). Zero hardcoded UI strings —
  every visible label MUST live in both `res/values/strings.xml` and `res/values-ar/strings.xml`.
- Follow `DESIGN_OUTLINE.md` strictly: Tactile Outlined Mint-Emerald + Soft Lilac + Fresh Lime
  visual language (`1.5dp` ink outline borders, tactile bottom shadow lip, pill buttons,
  floating 4-tab outlined bottom navigation bar).

## 3. SCOPE & PRIVACY
- Single-user private personal LifeOS (no social feeds, no ads, no analytics trackers, no secrets in Git).
- Optional modules (Personal Finance, Cloud Sync, Biometric App Lock) must remain toggleable in Settings.
