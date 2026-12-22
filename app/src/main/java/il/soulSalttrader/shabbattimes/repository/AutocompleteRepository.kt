package il.soulSalttrader.shabbattimes.repository

import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult

fun interface AutocompleteRepository {
    suspend fun autocomplete(query: String): NetworkResult<List<ResolvedLocation>>
}
