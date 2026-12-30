package il.soulSalttrader.shabbattimes.data.location.current

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.data.CurrentLocationDao
import il.soulSalttrader.shabbattimes.data.database.AppDatabase
import il.soulSalttrader.shabbattimes.di.InMemory
import il.soulSalttrader.shabbattimes.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.repository.CurrentLocationRepositoryImpl
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CurrentLocationModule {
    @Binds
    @Singleton
    @InMemory
    abstract fun bindCurrentLocationRepository(impl: CurrentLocationRepositoryImpl): CurrentLocationRepository

    companion object {
        @Provides
        fun provideCurrentLocationDao(db: AppDatabase): CurrentLocationDao = db.currentLocationDao()
    }
}
