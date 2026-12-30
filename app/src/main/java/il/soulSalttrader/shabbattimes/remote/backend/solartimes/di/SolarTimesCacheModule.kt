package il.soulSalttrader.shabbattimes.remote.backend.solartimes.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.di.ApplicationScope
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheErrorReporter
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.CachedSolarTimesRepository
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.SolarTimesCacheConfig
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.createCachedSolarTimesRepository
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesCacheControl
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
import jakarta.inject.Singleton
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SolarTimesCacheModule {

    @Binds
    abstract fun bindSolarTimesLookup(impl: CachedSolarTimesRepository): SolarTimesLookup

    @Binds
    abstract fun bindSolarTimesCacheControl(impl: CachedSolarTimesRepository): SolarTimesCacheControl

    companion object {
        @Provides
        fun provideSolarTimesCacheConfig(): SolarTimesCacheConfig = SolarTimesCacheConfig()

        @Provides
        @Singleton
        fun provideCachedSolarTimesRepository(
            delegate: SolarTimesRepository,
            config: SolarTimesCacheConfig,
            clock: Clock,
            @ApplicationScope scope: CoroutineScope,
            errorReporter: CacheErrorReporter,
        ): CachedSolarTimesRepository = createCachedSolarTimesRepository(delegate, config, clock, scope, errorReporter)
    }
}
