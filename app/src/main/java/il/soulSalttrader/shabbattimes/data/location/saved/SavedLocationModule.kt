package il.soulSalttrader.shabbattimes.data.location.saved

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.data.SavedLocationDao
import il.soulSalttrader.shabbattimes.data.database.AppDatabase
import il.soulSalttrader.shabbattimes.di.InMemory
import il.soulSalttrader.shabbattimes.repository.SavedLocationsRepository
import il.soulSalttrader.shabbattimes.repository.SavedLocationsRepositoryInMemory
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SavedLocationModule {
    @Binds
    @Singleton
    @InMemory
    abstract fun bindSavedLocationsRepository(impl: SavedLocationsRepositoryInMemory): SavedLocationsRepository

    companion object {
        @Provides
        fun provideSavedLocationDao(db: AppDatabase): SavedLocationDao = db.savedLocationDao()
    }
}
