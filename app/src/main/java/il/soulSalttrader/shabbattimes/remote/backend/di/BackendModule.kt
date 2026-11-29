package il.soulSalttrader.shabbattimes.remote.backend.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.BuildConfig
import il.soulSalttrader.shabbattimes.Debug
import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig
import il.soulSalttrader.shabbattimes.remote.backend.network.BackendInstallationIdInterceptor
import il.soulSalttrader.shabbattimes.remote.backend.network.createBackendHttpClient
import il.soulSalttrader.shabbattimes.repository.InstallationIdRepository
import jakarta.inject.Singleton
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
internal object BackendModule {

    @Provides
    @Singleton
    internal fun provideBackendApiConfig(): BackendApiConfig {
        val raw = BuildConfig.BACKEND_BASE_URL.let { if (it.endsWith("/")) it else "$it/" }
        val url = raw.toHttpUrl()
        require(BuildConfig.DEBUG || url.isHttps) { "Release builds must use an https backend URL" }
        return BackendApiConfig(url)
    }

    @Provides
    @Singleton
    @BackendOkHttp
    internal fun provideBackendHttpClient(installationId: InstallationIdRepository): OkHttpClient =
        createBackendHttpClient(Debug.enabled, BackendInstallationIdInterceptor(installationId))

    @Provides
    @Singleton
    @BackendRetrofit
    internal fun provideBackendRetrofit(config: BackendApiConfig, @BackendOkHttp client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(config.baseUrl)
            .client(client)
            .addConverterFactory(JsonConfig.json.asConverterFactory("application/json".toMediaType()))
            .build()
}
