package il.soulSalttrader.shabbattimes.lifecycle.di

import androidx.lifecycle.ProcessLifecycleOwner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.lifecycle.AndroidAppForegroundObserver
import il.soulSalttrader.shabbattimes.lifecycle.AppForegroundObserver
import javax.inject.Singleton

// ProcessLifecycleOwner is initialized by androidx.startup at app start;
// if manifest removes the androidx.startup provider, initialize it yourself first,
// or this lifecycle stays at INITIALIZED forever and the backend is never probed.
@Module
@InstallIn(SingletonComponent::class)
object AppForegroundModule {

    @Provides
    @Singleton
    fun provideAppForegroundObserver(): AppForegroundObserver =
        AndroidAppForegroundObserver(ProcessLifecycleOwner.get().lifecycle)
}
