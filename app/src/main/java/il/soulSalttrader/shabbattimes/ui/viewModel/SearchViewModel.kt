package il.soulSalttrader.shabbattimes.ui.viewModel

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.common.constants.LocationConfig.MAX_SAVED_LOCATIONS
import il.soulSalttrader.shabbattimes.model.SaveLocationResult
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.settings.OneTimeMessageTracker
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.ui.event.SearchEvent
import il.soulSalttrader.shabbattimes.ui.event.UiEvent
import il.soulSalttrader.shabbattimes.ui.normalizedOrEmpty
import il.soulSalttrader.shabbattimes.ui.normalizedOrNull
import il.soulSalttrader.shabbattimes.ui.search.SearchResultState
import il.soulSalttrader.shabbattimes.ui.search.SearchUiState
import il.soulSalttrader.shabbattimes.useCase.GetLocationSuggestionsUseCase
import il.soulSalttrader.shabbattimes.useCase.SaveLocationUseCase
import jakarta.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val saveLocationUseCase: SaveLocationUseCase,
    private val getLocationSuggestion: GetLocationSuggestionsUseCase,
    oneTimeMessageTracker: OneTimeMessageTracker,
) : BaseViewModel(oneTimeMessageTracker) {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    init { observeSearches() }

    fun dispatch(event: UiEvent) {
        val newState = _state.updateAndGet { current ->
            when (event) {
                is SearchEvent -> event.reducer reduce current
                else -> current
            }
        }

        when (event) {
            is SearchEvent.SuggestionSelected -> handleSuggestionSelected(newState)
            else -> Unit
        }
    }

    /**
     * A search is pending exactly while the state says Loading.
     * A new or cleared query cancels it.
     * */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSearches() {
        viewModelScope.launch {
            _state
                .map { state ->
                    state.query.normalizedOrEmpty()
                        .takeIf { state.suggestionResults is SearchResultState.Loading }
                }
                .distinctUntilChanged()
                .flatMapLatest { query -> if (query == null) emptyFlow() else search(query) }
                .collect { result -> _state.update { result.reducer reduce it } }
        }
    }

    private fun search(query: String): Flow<SearchEvent> =
        flow {
            delay(SEARCH_DEBOUNCE)
            val event = when (val result = getLocationSuggestion(query)) {
                is NetworkResult.Success -> SearchEvent.SuggestionsLoaded(query, result.data)
                is NetworkResult.Failure -> SearchEvent.SuggestionsLoadFailed(query, result.cause)
            }
            emit(event)
        }.catch { cause ->
            // Inside flatMapLatest, so one failure does not end later searches.
            emit(SearchEvent.SuggestionsLoadFailed(query, cause))
        }

    private fun handleSuggestionSelected(state: SearchUiState) {
        val resolved = state.selectedSuggestion.normalizedOrNull() ?: return

        viewModelScope.launch {
            when (saveLocationUseCase(resolved)) {
                SaveLocationResult.LimitReached -> emitEffect(
                    UiEffect.ShowSnackBar(
                        message = UiText.Resource(
                            id = R.string.search_limit_reached,
                            args = listOf(MAX_SAVED_LOCATIONS),
                        ),
                        actionLabel = UiText.Resource(R.string.search_limit_action),
                        onAction = { dispatch(SearchEvent.SearchVisibilityChanged(false)) },
                    ),
                )
                SaveLocationResult.Success ->
                    emitEffect(UiEffect.ShowToast(UiText.Resource(R.string.location_added)))
            }
        }
    }

    private companion object {
        val SEARCH_DEBOUNCE = 300.milliseconds
    }
}
