package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.remote.backend.di.BackendRetrofit
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.BackendReverseApi
import jakarta.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal object BackendReverseModule {

    @Provides
    @Singleton
    internal fun provideBackendReverseApi(@BackendRetrofit retrofit: Retrofit): BackendReverseApi =
        retrofit.create(BackendReverseApi::class.java)
}
