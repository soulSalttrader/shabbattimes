package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.model.LocationSuggestion

fun interface AutocompleteRepository {
    suspend fun autocomplete(query: String): NetworkResult<List<LocationSuggestion>>
}
