package il.soulSalttrader.shabbattimes.remote.backend.solartimes.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.remote.backend.di.BackendRetrofit
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.BackendSolarTimesApi
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.BackendSolarTimesRepository
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository
import jakarta.inject.Singleton
import retrofit2.Retrofit
import kotlinx.coroutines.CoroutineDispatcher

@Module
@InstallIn(SingletonComponent::class)
internal object BackendSolarTimesModule {

    @Provides
    @Singleton
    internal fun provideBackendSolarTimesApi(@BackendRetrofit retrofit: Retrofit): BackendSolarTimesApi =
        retrofit.create(BackendSolarTimesApi::class.java)

    @Provides
    @Singleton
    @RemoteSolarTimes
    internal fun provideBackendSolarTimesRepository(
        api: BackendSolarTimesApi,
        dispatcher: CoroutineDispatcher,
    ): SolarTimesRepository = BackendSolarTimesRepository(api, dispatcher)
}
