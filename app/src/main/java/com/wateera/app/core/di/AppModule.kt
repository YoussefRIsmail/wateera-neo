package com.wateera.app.core.di

import android.content.Context
import androidx.room.Room
import com.wateera.app.core.database.WateeraDao
import com.wateera.app.core.database.WateeraDatabase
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
        Room.databaseBuilder(context, WateeraDatabase::class.java, "wateera_lifeos.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideDao(db: WateeraDatabase): WateeraDao = db.wateeraDao()
}
