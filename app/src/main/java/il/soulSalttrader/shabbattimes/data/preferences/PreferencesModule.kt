package il.soulSalttrader.shabbattimes.data.preferences

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.core.domain.repository.UserPreferencesRepository
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PreferencesModule {

    @Provides
    @Singleton
    fun providePreferencesRepository(
        userPreferences: UserPreferences,
    ): UserPreferencesRepository = PersistentUserPreferencesRepository(userPreferences)
}
