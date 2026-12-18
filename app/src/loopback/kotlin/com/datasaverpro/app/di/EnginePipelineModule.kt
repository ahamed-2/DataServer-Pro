package com.datasaverpro.app.di

import com.datasaverpro.app.log.Logger
import com.datasaverpro.app.network.PacketPipeline
import com.datasaverpro.app.network.PacketPipelineFactory
import com.datasaverpro.app.network.UidResolver
import com.datasaverpro.app.network.loopback.LoopbackPacketPipeline
import com.datasaverpro.app.stats.StatsCollector
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Engine binding for the DEFAULT (loopback) build. Present only in
 * app/src/loopback; the netstack build ships a same-named module instead.
 */
@Module
@InstallIn(SingletonComponent::class)
object EnginePipelineModule {

    @Provides
    @Singleton
    fun providePipelineFactory(
        stats: StatsCollector,
        uidResolver: UidResolver,
        logger: Logger,
    ): PacketPipelineFactory = object : PacketPipelineFactory {
        override fun create(): PacketPipeline = LoopbackPacketPipeline(stats, uidResolver, logger)
    }
}
