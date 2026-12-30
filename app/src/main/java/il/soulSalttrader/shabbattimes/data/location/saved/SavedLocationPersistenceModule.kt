package il.soulSalttrader.shabbattimes.data.location.saved

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import il.soulSalttrader.shabbattimes.di.Persisted
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SavedLocationPersistenceModule {

    @Binds
    @Singleton
    @Persisted
    abstract fun bindSavedLocationsRepository(impl: SavedLocationsRepositoryRoom): SavedLocationsRepository
}
