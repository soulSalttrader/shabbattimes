package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete.AutocompleteRepository
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

internal class FakeAutocompleteRepository : AutocompleteRepository {
    val queries = mutableListOf<String>()

    var answer: (String) -> NetworkResult<List<LocationSuggestion>> = {
        NetworkResult.Success(listOf(jerusalemSuggestion()))
    }

    override suspend fun autocomplete(query: String): NetworkResult<List<LocationSuggestion>> {
        queries += query
        delay(LATENCY)
        return answer(query)
    }

    companion object {
        val LATENCY = 100.milliseconds
    }
}
