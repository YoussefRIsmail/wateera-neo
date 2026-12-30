# Wateera (وَتيرة) — Clean Architecture (`v3.0.0`)

## Layer Separation (`com.wateera.app`)
- **`domain/engine/`**: Pure Kotlin business rules (`RecurrenceEngine`, `ConflictDetector`, `StreakAndAnalyticsEngine`, `DomainCalculators`). Zero Android dependencies; 100% unit-tested.
- **`domain/repository/`**: 7 backend-agnostic repository interfaces (`TaskRepository`, `HabitRepository`, `CalendarRepository`, `PlanningRepository`, `KnowledgeRepository`, `FinanceRepository`, `BackupSyncRepository`).
- **`data/local/`**: Room v4 (`WateeraDatabase`, 12 normalized tables including `SyncOperationEntity`, 7 DAOs) + `UserPreferencesStore` (DataStore).
- **`data/repository/`**: Transactional Room implementations that enqueue `SyncOperationEntity` records on writes and power SAF JSON Backup/Restore + Finance CSV export.
- **`data/work/`**: `WateeraReminderWorker` (local notification channel) and `WateeraSyncWorker` (network-constrained background sync).
- **`core/di/`**: `DatabaseModule` (`@Provides`) + `RepositoryModule` (`@Binds`).
- **`core/designsystem/`**: Tactile Outlined Mint-Emerald theme & reusable components.
- **`core/security/`**: `BiometricLockGate` (`BiometricPrompt`).
- **`feature/`**: 6 dedicated Hilt ViewModels (`AppShellViewModel`, `TodayViewModel`, `CalendarViewModel`, `InsightsViewModel`, `LifeHubViewModel`, `ItemDetailViewModel`, `SettingsViewModel`) + 10 full-CRUD screens.
