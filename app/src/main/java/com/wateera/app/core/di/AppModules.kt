package com.wateera.app.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wateera.app.data.local.*
import com.wateera.app.data.repository.*
import com.wateera.app.domain.repository.*
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    private val MIGRATION_1_2 = object : Migration(1, 2) { override fun migrate(db: SupportSQLiteDatabase) {} }
    private val MIGRATION_2_3 = object : Migration(2, 3) { override fun migrate(db: SupportSQLiteDatabase) {} }
    private val MIGRATION_3_4 = object : Migration(3, 4) { override fun migrate(db: SupportSQLiteDatabase) {} }

    fun provideDatabase(@ApplicationContext context: Context): WateeraDatabase =
        Room.databaseBuilder(context, WateeraDatabase::class.java, "wateera_lifeos_v3.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides fun provideTaskDao(db: WateeraDatabase): TaskDao = db.taskDao()
    @Provides fun provideHabitDao(db: WateeraDatabase): HabitDao = db.habitDao()
    @Provides fun provideCalendarDao(db: WateeraDatabase): CalendarDao = db.calendarDao()
    @Provides fun providePlanningDao(db: WateeraDatabase): PlanningDao = db.planningDao()
    @Provides fun provideKnowledgeDao(db: WateeraDatabase): KnowledgeDao = db.knowledgeDao()
    @Provides fun provideFinanceDao(db: WateeraDatabase): FinanceDao = db.financeDao()
    @Provides fun provideSyncDao(db: WateeraDatabase): SyncDao = db.syncDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindTaskRepo(impl: TaskRepositoryImpl): TaskRepository
    @Binds @Singleton abstract fun bindHabitRepo(impl: HabitRepositoryImpl): HabitRepository
    @Binds @Singleton abstract fun bindCalendarRepo(impl: CalendarRepositoryImpl): CalendarRepository
    @Binds @Singleton abstract fun bindPlanningRepo(impl: PlanningRepositoryImpl): PlanningRepository
    @Binds @Singleton abstract fun bindKnowledgeRepo(impl: KnowledgeRepositoryImpl): KnowledgeRepository
    @Binds @Singleton abstract fun bindFinanceRepo(impl: FinanceRepositoryImpl): FinanceRepository
    @Binds @Singleton abstract fun bindBackupSyncRepo(impl: BackupSyncRepositoryImpl): BackupSyncRepository
}
