package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.remote.backend.api.deviceLanguage
import il.soulSalttrader.shabbattimes.remote.backend.di.BackendRetrofit
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete.BackendAutocompleteApi
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete.BackendAutocompleteRepository
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete.AutocompleteRepository
import jakarta.inject.Singleton
import retrofit2.Retrofit
import kotlinx.coroutines.CoroutineDispatcher

@Module
@InstallIn(SingletonComponent::class)
internal object BackendAutocompleteModule {

    @Provides
    @Singleton
    internal fun provideBackendAutocompleteApi(@BackendRetrofit retrofit: Retrofit): BackendAutocompleteApi =
        retrofit.create(BackendAutocompleteApi::class.java)

    @Provides
    @Singleton
    internal fun provideAutocompleteRepository(
        api: BackendAutocompleteApi,
        dispatcher: CoroutineDispatcher,
    ): AutocompleteRepository =
        BackendAutocompleteRepository(api, dispatcher, ::deviceLanguage)
}
