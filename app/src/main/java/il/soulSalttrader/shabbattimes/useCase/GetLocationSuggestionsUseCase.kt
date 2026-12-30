package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete.AutocompleteRepository
import jakarta.inject.Inject

class GetLocationSuggestionsUseCase @Inject constructor(
    private val autocompleteRepository: AutocompleteRepository,
) {
    suspend operator fun invoke(query: String): NetworkResult<List<LocationSuggestion>> {
        val text = query.trim()
        if (text.length < MIN_QUERY_LENGTH) return NetworkResult.Success(emptyList())
        return autocompleteRepository.autocomplete(text)
    }

    companion object {
        const val MIN_QUERY_LENGTH = 2
        const val MAX_QUERY_LENGTH = 50
    }
}
