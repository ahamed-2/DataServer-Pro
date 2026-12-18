package com.datasaverpro.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.datasaverpro.app.data.datastore.DataSaverJson
import com.datasaverpro.app.data.datastore.dataSaverDataStore
import com.datasaverpro.app.data.db.AppUsageDao
import com.datasaverpro.app.data.db.DailyUsageDao
import com.datasaverpro.app.data.db.LogDao
import com.datasaverpro.app.data.db.DataSaverDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideJson(): Json = DataSaverJson

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.dataSaverDataStore

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DataSaverDatabase =
        Room.databaseBuilder(context, DataSaverDatabase::class.java, DataSaverDatabase.NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideLogDao(db: DataSaverDatabase): LogDao = db.logDao()

    @Provides
    fun provideAppUsageDao(db: DataSaverDatabase): AppUsageDao = db.appUsageDao()

    @Provides
    fun provideDailyUsageDao(db: DataSaverDatabase): DailyUsageDao = db.dailyUsageDao()

    @Provides
    @Singleton
    @AppScope
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
