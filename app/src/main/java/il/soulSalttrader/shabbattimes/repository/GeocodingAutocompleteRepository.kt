package il.soulSalttrader.shabbattimes.repository

import il.soulSalttrader.shabbattimes.common.suspendRunCatching
import il.soulSalttrader.shabbattimes.di.GeoapifyService
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.network.dto.GeoapifyResultDto
import il.soulSalttrader.shabbattimes.network.dto.toResolvedLocation
import il.soulSalttrader.shabbattimes.model.LocationSuggestion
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
            geoapifyService.api.autocomplete(queryText = query).results?.map { it.toLocationSuggestion() } ?: emptyList()
        }.fold(
            onSuccess = { NetworkResult.Success(it) },
            onFailure = { NetworkResult.Failure(it) },
        )
    }
}

private fun GeoapifyResultDto.toLocationSuggestion() = LocationSuggestion(
    location = toResolvedLocation(),
    description = fullAddress,
)
