package il.soulSalttrader.shabbattimes.infrastructure.cache.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheErrorReporter
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object CacheErrorReporterModule {

    @Provides
    @Singleton
    fun provideCacheErrorReporter(): CacheErrorReporter = CacheErrorReporter.None
}
