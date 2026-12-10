package il.soulSalttrader.shabbattimes.remote.backend.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.BuildConfig
import il.soulSalttrader.shabbattimes.Debug
import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendProbeTrigger
import il.soulSalttrader.shabbattimes.remote.backend.network.BackendFailureReportingInterceptor
import il.soulSalttrader.shabbattimes.remote.backend.network.BackendInstallationIdInterceptor
import il.soulSalttrader.shabbattimes.remote.backend.network.createBackendHttpClient
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.BackendSolarTimesApi
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.BackendSolarTimesRepository
import il.soulSalttrader.shabbattimes.repository.InstallationIdRepository
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository
import jakarta.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.CoroutineDispatcher

@Module
@InstallIn(SingletonComponent::class)
internal object BackendModule {

    @Provides
    @Singleton
    internal fun provideBackendApiConfig(): BackendApiConfig =
        BackendApiConfig.from(BuildConfig.BACKEND_BASE_URL, allowCleartext = BuildConfig.DEBUG)

    @Provides
    @Singleton
    @BackendOkHttp
    internal fun provideBackendHttpClient(
        installationId: InstallationIdRepository,
        probeTrigger: BackendProbeTrigger,
    ): OkHttpClient = createBackendHttpClient(
        isDebug = Debug.enabled,
        installationId = BackendInstallationIdInterceptor(installationId),
        failureReporting = BackendFailureReportingInterceptor(probeTrigger),
    )

    @Provides
    @Singleton
    @BackendRetrofit
    internal fun provideBackendRetrofit(config: BackendApiConfig, @BackendOkHttp client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(config.baseUrl)
            .client(client)
            .addConverterFactory(JsonConfig.json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideBackendSolarTimesApi(@BackendRetrofit retrofit: Retrofit): BackendSolarTimesApi =
        retrofit.create(BackendSolarTimesApi::class.java)

    @Provides
    @Singleton
    internal fun provideBackendSolarTimesRepository(
        api: BackendSolarTimesApi,
        dispatcher: CoroutineDispatcher,
    ): SolarTimesRepository = BackendSolarTimesRepository(api, dispatcher)
}
