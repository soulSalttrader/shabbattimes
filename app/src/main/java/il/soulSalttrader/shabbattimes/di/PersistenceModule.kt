package il.soulSalttrader.shabbattimes.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.data.location.saved.SavedLocationsRepositoryRoom
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.data.location.current.CurrentLocationRepositoryRoom
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PersistenceModule {

    @Binds
    @Singleton
    @Persisted
    abstract fun bindSavedLocationsRepo(impl: SavedLocationsRepositoryRoom): SavedLocationsRepository

    @Binds
    @Singleton
    @Persisted
    abstract fun bindCurrentLocationRepo(impl: CurrentLocationRepositoryRoom): CurrentLocationRepository
}
