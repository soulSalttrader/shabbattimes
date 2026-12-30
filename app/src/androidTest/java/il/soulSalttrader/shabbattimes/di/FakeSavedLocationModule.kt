package il.soulSalttrader.shabbattimes.di

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import il.soulSalttrader.shabbattimes.data.location.saved.SavedLocationPersistenceModule
import il.soulSalttrader.shabbattimes.repository.FakeSavedLocationsRepository
import javax.inject.Singleton

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [SavedLocationPersistenceModule::class],
)
object FakeSavedLocationModule {
    val fakeSavedLocations = FakeSavedLocationsRepository()

    @Provides
    @Singleton
    @Persisted
    fun provideSavedLocationsRepository(): SavedLocationsRepository = fakeSavedLocations
}
