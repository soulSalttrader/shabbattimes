package il.soulSalttrader.shabbattimes.infrastructure.location

import com.google.android.gms.location.FusedLocationProviderClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.Debug
import il.soulSalttrader.shabbattimes.di.ApplicationScope
import il.soulSalttrader.shabbattimes.repository.PermissionRepository
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineScope

@Module
@InstallIn(SingletonComponent::class)
internal object GpsModule {
    @Provides
    fun provideGpsConfig(): GpsConfig = GpsConfig.forBuild(Debug.enabled)

    @Provides
    @Singleton
    fun provideGpsLocationRepository(
        fusedClient: FusedLocationProviderClient,
        @ApplicationScope scope: CoroutineScope,
        config: GpsConfig,
        permissionRepository: PermissionRepository,
    ): GpsLocationRepository = FusedGpsLocationRepository(fusedClient, scope, config, permissionRepository)
}
