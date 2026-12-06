package il.soulSalttrader.shabbattimes.di

import android.content.Context
import android.net.ConnectivityManager
import androidx.core.content.getSystemService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.network.observer.InternetAccessSource
import il.soulSalttrader.shabbattimes.network.observer.ConnectivityManagerInternetAccessSource
import il.soulSalttrader.shabbattimes.network.observer.DebouncedInternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.InternetAccessObserver
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineScope

@Module
@InstallIn(SingletonComponent::class)
object NetworkConnectivityObserverModule {

    @Singleton
    @Provides
    fun provideConnectivityManager(
        @ApplicationContext context: Context,
    ): ConnectivityManager = context.getSystemService<ConnectivityManager>()!!

    @Singleton
    @Provides
    fun provideConnectivityFlowSource(
        connectivityManager: ConnectivityManager,
    ): InternetAccessSource = ConnectivityManagerInternetAccessSource(connectivityManager)

    @Singleton
    @Provides
    fun provideNetworkObserver(
        source: InternetAccessSource,
        @ApplicationScope scope: CoroutineScope,
    ): InternetAccessObserver = DebouncedInternetAccessObserver(source, scope)
}
