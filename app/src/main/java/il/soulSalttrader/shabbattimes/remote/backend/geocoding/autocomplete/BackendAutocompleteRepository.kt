package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.api.backendLanguageFor
import il.soulSalttrader.shabbattimes.remote.backend.error.backendResult
import il.soulSalttrader.shabbattimes.repository.AutocompleteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal class BackendAutocompleteRepository(
    private val api: BackendAutocompleteApi,
    private val dispatcher: CoroutineDispatcher,
    private val deviceLanguage: () -> String?,
) : AutocompleteRepository {
    override suspend fun autocomplete(query: String): NetworkResult<List<LocationSuggestion>> =
        withContext(dispatcher) {
            backendResult {
                api.autocomplete(
                    text = query,
                    lang = backendLanguageFor(deviceLanguage()),
                ).data.toDomain()
            }
        }
}
