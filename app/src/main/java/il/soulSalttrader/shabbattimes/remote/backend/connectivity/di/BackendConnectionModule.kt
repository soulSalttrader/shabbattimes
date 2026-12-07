package il.soulSalttrader.shabbattimes.remote.backend.connectivity.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendHealthApi
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionObserver
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendReachabilityChecker
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendRetrofitReachabilityChecker
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendPollingConnectionObserver
import il.soulSalttrader.shabbattimes.remote.backend.di.BackendRetrofit
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class BackendConnectionModule {

    // BackendPollingConnectionObserver is @Singleton, so every consumer shares one polling loop.
    @Binds
    abstract fun bindBackendConnectionObserver(
        impl: BackendPollingConnectionObserver,
    ): BackendConnectionObserver

    @Binds
    abstract fun bindBackendReachabilityChecker(
        impl: BackendRetrofitReachabilityChecker,
    ): BackendReachabilityChecker

    // Abstract class + companion is the documented Dagger shape for mixing @Binds and @Provides.
    companion object {

        @Provides
        @Singleton
        fun provideBackendHealthApi(@BackendRetrofit retrofit: Retrofit): BackendHealthApi =
            retrofit.create(BackendHealthApi::class.java)
    }
}
