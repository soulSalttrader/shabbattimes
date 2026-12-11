package il.soulSalttrader.shabbattimes.network.observer.di

import android.content.Context
import android.net.ConnectivityManager
import androidx.core.content.getSystemService
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.network.observer.ConnectivityManagerInternetAccessSource
import il.soulSalttrader.shabbattimes.network.observer.DebouncedInternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.InternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.InternetAccessSource
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class InternetAccessModule {

    @Binds
    @Singleton
    abstract fun bindInternetAccessSource(
        impl: ConnectivityManagerInternetAccessSource,
    ): InternetAccessSource

    @Binds
    @Singleton
    abstract fun bindInternetAccessObserver(
        impl: DebouncedInternetAccessObserver,
    ): InternetAccessObserver

    companion object {
        @Provides
        @Singleton
        fun provideConnectivityManager(
            @ApplicationContext context: Context,
        ): ConnectivityManager = context.getSystemService<ConnectivityManager>()!!
    }
}
