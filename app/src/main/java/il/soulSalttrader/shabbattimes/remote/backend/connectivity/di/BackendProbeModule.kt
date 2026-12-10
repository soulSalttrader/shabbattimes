package il.soulSalttrader.shabbattimes.remote.backend.connectivity.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendProbeRequests
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendProbeTrigger

@Module
@InstallIn(SingletonComponent::class)
internal abstract class BackendProbeModule {

    @Binds
    abstract fun bindBackendProbeTrigger(impl: BackendProbeRequests): BackendProbeTrigger
}
