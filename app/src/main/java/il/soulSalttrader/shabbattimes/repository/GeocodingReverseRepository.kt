package il.soulSalttrader.shabbattimes.repository

import il.soulSalttrader.shabbattimes.common.suspendRunCatching
import il.soulSalttrader.shabbattimes.di.GeoapifyService
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.normalize
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.network.dto.toResolvedLocation
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class GeocodingReverseRepository @Inject constructor(
    private val geoapifyService: GeoapifyService,
    private val dispatcher: CoroutineDispatcher,
) : ReverseRepository {

    override suspend fun reverse(coordinates: Coordinates) = withContext(dispatcher) {
        suspendRunCatching {
            geoapifyService.api
                .reverseGeocode(coordinates.latitude, coordinates.longitude)
                .results
                ?.firstOrNull()
                ?.toResolvedLocation(requestCoordinates = coordinates.normalize())
        }.fold(
            onSuccess = { NetworkResult.Success(it) },
            onFailure = { NetworkResult.Failure(it) },
        )
    }
}
