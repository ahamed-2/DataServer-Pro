package com.datasaverpro.app.di

import android.content.Context
import android.net.ConnectivityManager
import android.os.Process
import com.datasaverpro.app.data.model.SelectionMode
import com.datasaverpro.app.log.Logger
import com.datasaverpro.app.log.DataSaverLogger
import com.datasaverpro.app.module.ModuleChain
import com.datasaverpro.app.module.TrafficModule
import com.datasaverpro.app.network.ConnectionManager
import com.datasaverpro.app.network.ConnectionOwnerLookup
import com.datasaverpro.app.network.DnsCache
import com.datasaverpro.app.network.UidResolver
import com.datasaverpro.app.repository.AppInfoLookup
import com.datasaverpro.app.repository.AppSelectionRepository
import com.datasaverpro.app.repository.LogRepository
import com.datasaverpro.app.repository.SettingsRepository
import com.datasaverpro.app.repository.StatsRepository
import com.datasaverpro.app.rules.DeviceStateMonitor
import com.datasaverpro.app.rules.RuleEngine
import com.datasaverpro.app.stats.StatsCollector
import com.datasaverpro.app.throttle.ThrottleManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

/** Wires the framework-light engine singletons together. */
@Module
@InstallIn(SingletonComponent::class)
object EngineModule {

    @Provides
    @Singleton
    fun provideLogger(logRepository: LogRepository, @AppScope scope: CoroutineScope): Logger =
        DataSaverLogger(logRepository, scope)

    @Provides
    @Singleton
    fun provideDnsCache(): DnsCache = DnsCache()

    @Provides
    @Singleton
    fun provideRuleEngine(
        settingsRepository: SettingsRepository,
        selectionRepository: AppSelectionRepository,
        appInfo: AppInfoLookup,
        deviceStateMonitor: DeviceStateMonitor,
        @AppScope scope: CoroutineScope,
    ): RuleEngine = RuleEngine(
        settingsRepository = settingsRepository,
        selectionRepository = selectionRepository,
        appInfo = appInfo,
        deviceStateMonitor = deviceStateMonitor,
        ownUid = Process.myUid(),
        scope = scope,
    )

    @Provides
    @Singleton
    fun provideUidResolver(
        @ApplicationContext context: Context,
        logger: Logger,
        ruleEngine: RuleEngine,
        appInfo: AppInfoLookup,
    ): UidResolver {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val lookup = ConnectionOwnerLookup { protocol, local, remote ->
            cm?.getConnectionOwnerUid(protocol, local, remote) ?: UidResolver.INVALID_UID
        }
        return UidResolver(
            lookup = lookup,
            logger = logger,
            singleControlledUidProvider = {
                val snap = ruleEngine.snapshot.value
                if (snap.settings.selectionMode == SelectionMode.ONLY_SELECTED && snap.selected.size == 1) {
                    appInfo.uidForPackage(snap.selected.first())
                } else {
                    null
                }
            },
        )
    }

    @Provides
    @Singleton
    fun provideThrottleManager(
        ruleEngine: RuleEngine,
        @AppScope scope: CoroutineScope,
        logger: Logger,
    ): ThrottleManager = ThrottleManager(ruleEngine, scope, logger)

    @Provides
    @Singleton
    fun provideStatsCollector(
        statsRepository: StatsRepository,
        usageHistory: com.datasaverpro.app.repository.UsageHistoryRepository,
        appInfo: AppInfoLookup,
    ): StatsCollector = StatsCollector(statsRepository, usageHistory, appInfo)

    @Provides
    @Singleton
    fun provideConnectionManager(stats: StatsCollector, logger: Logger): ConnectionManager =
        ConnectionManager(stats, logger)

    @Provides
    @Singleton
    fun provideModuleChain(modules: Set<@JvmSuppressWildcards TrafficModule>): ModuleChain =
        ModuleChain(modules)
}
