package il.soulSalttrader.shabbattimes.repository

import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.model.LocationSuggestion

fun interface AutocompleteRepository {
    suspend fun autocomplete(query: String): NetworkResult<List<LocationSuggestion>>
}
