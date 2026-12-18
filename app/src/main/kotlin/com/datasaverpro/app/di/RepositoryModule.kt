package com.datasaverpro.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.datasaverpro.app.data.db.AppUsageDao
import com.datasaverpro.app.data.db.DailyUsageDao
import com.datasaverpro.app.data.db.LogDao
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.AppSelectionRepository
import com.datasaverpro.app.repository.DataStoreAppSelectionRepository
import com.datasaverpro.app.repository.DataStoreSettingsRepository
import com.datasaverpro.app.repository.InstalledAppsRepository
import com.datasaverpro.app.repository.LogRepository
import com.datasaverpro.app.repository.PackageManagerAppRepository
import com.datasaverpro.app.repository.RoomLogRepository
import com.datasaverpro.app.repository.RoomStatsRepository
import com.datasaverpro.app.repository.RoomUsageHistoryRepository
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.repository.StatsRepository
import com.datasaverpro.app.repository.UsageHistoryRepository
import com.datasaverpro.app.rules.DeviceStateMonitor
import com.datasaverpro.app.service.DeviceStateMonitorImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideSettingsRepository(
        dataStore: DataStore<Preferences>,
        json: Json,
    ): SettingsRepository = DataStoreSettingsRepository(dataStore, json)

    @Provides
    @Singleton
    fun provideSelectionRepository(
        dataStore: DataStore<Preferences>,
    ): AppSelectionRepository = DataStoreAppSelectionRepository(dataStore)

    @Provides
    @Singleton
    fun provideLogRepository(dao: LogDao): LogRepository = RoomLogRepository(dao)

    @Provides
    @Singleton
    fun provideStatsRepository(dao: AppUsageDao): StatsRepository = RoomStatsRepository(dao)

    @Provides
    @Singleton
    fun provideUsageHistoryRepository(dao: DailyUsageDao): UsageHistoryRepository =
        RoomUsageHistoryRepository(dao)

    @Provides
    @Singleton
    fun provideInstalledApps(@ApplicationContext context: Context): InstalledAppsRepository =
        PackageManagerAppRepository(context)

    @Provides
    fun provideAppInfoLookup(repo: InstalledAppsRepository): AppInfoLookup = repo

    @Provides
    @Singleton
    fun provideDeviceStateMonitor(@ApplicationContext context: Context): DeviceStateMonitor =
        DeviceStateMonitorImpl(context)
}
