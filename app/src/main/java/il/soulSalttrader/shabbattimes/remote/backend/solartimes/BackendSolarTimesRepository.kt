package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesRequest
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.error.backendResult
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
internal class BackendSolarTimesRepository @Inject constructor(
    private val api: BackendSolarTimesApi,
    private val dispatcher: CoroutineDispatcher,
) : SolarTimesRepository {

    override suspend fun getSolarTimes(request: SolarTimesRequest): NetworkResult<SolarTimes> =
        withContext(dispatcher) {
            backendResult {
                api.getSolarTimes(
                    lat = request.coordinates.latitude,
                    lng = request.coordinates.longitude,
                    date = request.date.toString(),
                    timezone = request.timeZone.id,
                ).data.toDomain()
            }
        }
}
