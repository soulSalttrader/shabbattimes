package il.soulSalttrader.shabbattimes.data.preferences

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.repository.UserPreferencesRepository
import il.soulSalttrader.shabbattimes.repository.UserPreferencesRepositoryImpl
import il.soulSalttrader.shabbattimes.settings.UserPreferences
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PreferencesModule {

    @Provides
    @Singleton
    fun providePreferencesRepository(
        userPreferences: UserPreferences,
    ): UserPreferencesRepository = UserPreferencesRepositoryImpl(userPreferences)
}
