package il.soulSalttrader.shabbattimes.repository

import il.soulSalttrader.shabbattimes.common.suspendRunCatching
import il.soulSalttrader.shabbattimes.di.GeoapifyService
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.network.dto.toResolvedLocation
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class GeocodingAutocompleteRepository @Inject constructor(
    private val geoapifyService: GeoapifyService,
    private val dispatcher: CoroutineDispatcher,
) : AutocompleteRepository {
    override suspend fun autocomplete(query: String) = withContext(dispatcher) {
        suspendRunCatching {
            geoapifyService.api.autocomplete(queryText = query).results?.map { it.toResolvedLocation() }
                ?: emptyList()
        }.fold(
            onSuccess = { NetworkResult.Success(it) },
            onFailure = { NetworkResult.Failure(it) },
        )
    }
}
