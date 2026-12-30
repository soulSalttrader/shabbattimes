package il.soulSalttrader.shabbattimes.infrastructure.location

import android.annotation.SuppressLint
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import il.soulSalttrader.shabbattimes.model.LocationPermission
import il.soulSalttrader.shabbattimes.repository.PermissionRepository
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.suspendCancellableCoroutine

class FusedGpsLocationRepository @Inject constructor(
    private val fusedClient: FusedLocationProviderClient,
    private val scope: CoroutineScope,
    private val config: GpsConfig,
    permissionRepository: PermissionRepository,
) : GpsLocationRepository {

    @SuppressLint("MissingPermission")
    override suspend fun fetchLastKnownLocation() {
        suspendCancellableCoroutine<Location?> { continuation ->
            fusedClient.lastLocation
                .addOnSuccessListener { location -> continuation.resume(location) }
                .addOnFailureListener { cause -> continuation.resumeWithException(cause) }
        }?.let { manualLocation.emit(it) }
    }
    private val manualLocation = MutableSharedFlow<Location>(extraBufferCapacity = 1)

    @OptIn(ExperimentalCoroutinesApi::class)
    @SuppressLint("MissingPermission")
    override val location: Flow<Location?> = permissionRepository.permissionState
        .flatMapLatest { permission ->
            when (permission) {
                is LocationPermission.Granted -> merge(
                    callbackFlow {
                        val request = LocationRequest.Builder(config.accuracy.toPriority(), config.interval.inWholeMilliseconds)
                            .setMinUpdateDistanceMeters(config.minDistanceMeters)
                            .build()

                        val callback = object : LocationCallback() {
                            override fun onLocationResult(result: LocationResult) {
                                result.locations.lastOrNull()?.let { trySend(it) }
                            }
                        }

                        fusedClient.requestLocationUpdates(
                            request,
                            callback,
                            Looper.getMainLooper(),
                        )

                        awaitClose { fusedClient.removeLocationUpdates(callback) }
                    },
                    manualLocation,
                )
                else -> flowOf(null)
            }
        }.shareIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5_000),
            replay = 1,
        )
}

private fun GpsAccuracy.toPriority(): Int = when (this) {
    GpsAccuracy.High     -> Priority.PRIORITY_HIGH_ACCURACY
    GpsAccuracy.Balanced -> Priority.PRIORITY_BALANCED_POWER_ACCURACY
}
