package il.soulSalttrader.shabbattimes.data.location.current

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.di.Persisted
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CurrentLocationPersistenceModule {

    @Binds
    @Singleton
    @Persisted
    abstract fun bindCurrentLocationRepository(impl: CurrentLocationRepositoryRoom): CurrentLocationRepository
}
