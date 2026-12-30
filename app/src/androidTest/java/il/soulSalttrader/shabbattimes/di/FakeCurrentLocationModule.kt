package il.soulSalttrader.shabbattimes.di

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.data.location.current.CurrentLocationPersistenceModule
import il.soulSalttrader.shabbattimes.repository.FakeCurrentLocationRepository
import jakarta.inject.Singleton

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [CurrentLocationPersistenceModule::class],
)
object FakeCurrentLocationModule {
    val fakeCurrentLocation = FakeCurrentLocationRepository()

    @Provides
    @Singleton
    @Persisted
    fun provideCurrentLocationRepository(): CurrentLocationRepository = fakeCurrentLocation
}
