package com.datasaverpro.app.di

import com.datasaverpro.app.log.Logger
import com.datasaverpro.app.module.ConnectionLogModule
import com.datasaverpro.app.module.DefaultPolicyModule
import com.datasaverpro.app.module.TrafficModule
import com.datasaverpro.app.quota.QuotaGuard
import com.datasaverpro.app.rules.RuleEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * Registers the built-in [TrafficModule]s into the Hilt multiset consumed by
 * [com.datasaverpro.app.module.ModuleChain]. Adding a new module (quota, domain filter,
 * parental control, …) is a one-line `@Provides @IntoSet` here — the engine and
 * relay are untouched. That is the extensibility contract (change 11).
 */
@Module
@InstallIn(SingletonComponent::class)
object ModulesModule {

    @Provides
    @IntoSet
    fun provideDefaultPolicyModule(ruleEngine: RuleEngine, quotaGuard: QuotaGuard): TrafficModule =
        DefaultPolicyModule(ruleEngine, quotaGuard)

    @Provides
    @IntoSet
    fun provideConnectionLogModule(logger: Logger): TrafficModule =
        ConnectionLogModule(logger)
}
