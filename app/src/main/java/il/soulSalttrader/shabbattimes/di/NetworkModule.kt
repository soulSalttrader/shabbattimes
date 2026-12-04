package il.soulSalttrader.shabbattimes.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.Debug
import il.soulSalttrader.shabbattimes.network.ApiUrl.BASE_GEOAPIFY
import il.soulSalttrader.shabbattimes.network.GeoapifyApi
import il.soulSalttrader.shabbattimes.network.JsonConfig
import il.soulSalttrader.shabbattimes.network.OkHttpClientFactory
import jakarta.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideCoroutineDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    fun geoapifyService(@GeoapifyRetrofit retrofit: Retrofit): GeoapifyApi =
        GeoapifyService(retrofit).api

    @Provides
    @Singleton
    @GeoapifyRetrofit
    fun provideGeoapifyRetrofit(): Retrofit {
        val client = OkHttpClientFactory.create(Debug.enabled)
        val contentType = "application/json".toMediaType()

        return Retrofit.Builder()
            .baseUrl(BASE_GEOAPIFY)
            .client(client)
            .addConverterFactory(JsonConfig.json.asConverterFactory(contentType))
            .build()
    }
}
