package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.remote.backend.api.deviceLanguage
import il.soulSalttrader.shabbattimes.remote.backend.di.BackendRetrofit
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.BackendReverseApi
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.BackendReverseRepository
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.ReverseRepository
import jakarta.inject.Singleton
import retrofit2.Retrofit
import kotlinx.coroutines.CoroutineDispatcher

@Module
@InstallIn(SingletonComponent::class)
internal object BackendReverseModule {

    @Provides
    @Singleton
    internal fun provideBackendReverseApi(@BackendRetrofit retrofit: Retrofit): BackendReverseApi =
        retrofit.create(BackendReverseApi::class.java)

    @Provides
    @Singleton
    internal fun provideReverseRepository(
        api: BackendReverseApi,
        dispatcher: CoroutineDispatcher,
    ): ReverseRepository = BackendReverseRepository(api, dispatcher, ::deviceLanguage)
}
