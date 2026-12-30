package com.wateera.app.core.di

import android.content.Context
import androidx.room.Room
import com.wateera.app.core.database.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WateeraDatabase =
        Room.databaseBuilder(context, WateeraDatabase::class.java, "wateera_lifeos_v2.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideTaskDao(db: WateeraDatabase): TaskDao = db.taskDao()
    @Provides fun provideHabitDao(db: WateeraDatabase): HabitDao = db.habitDao()
    @Provides fun provideCalendarDao(db: WateeraDatabase): CalendarDao = db.calendarDao()
    @Provides fun providePlanningDao(db: WateeraDatabase): PlanningDao = db.planningDao()
    @Provides fun provideKnowledgeDao(db: WateeraDatabase): KnowledgeDao = db.knowledgeDao()
    @Provides fun provideFinanceDao(db: WateeraDatabase): FinanceDao = db.financeDao()
}
