package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.model.normalize
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.api.backendLanguageFor
import il.soulSalttrader.shabbattimes.remote.backend.error.backendResult
import il.soulSalttrader.shabbattimes.repository.ReverseRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal class BackendReverseRepository(
    private val api: BackendReverseApi,
    private val dispatcher: CoroutineDispatcher,
    private val deviceLanguage: () -> String?,
) : ReverseRepository {
    override suspend fun reverse(coordinates: Coordinates): NetworkResult<ResolvedLocation?> =
        withContext(dispatcher) {
            backendResult {
                val requested = coordinates.normalize()
                api.reverse(requested.latitude, requested.longitude, backendLanguageFor(deviceLanguage()))
                    .data.toDomain(requested)
            }
        }
}
