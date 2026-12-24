package il.soulSalttrader.shabbattimes.ui.event

import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.ui.Input
import il.soulSalttrader.shabbattimes.ui.Selection
import il.soulSalttrader.shabbattimes.ui.normalizedOrEmpty
import il.soulSalttrader.shabbattimes.ui.reducer.Reducible
import il.soulSalttrader.shabbattimes.ui.reducer.SearchReducer
import il.soulSalttrader.shabbattimes.ui.search.SearchResultState
import il.soulSalttrader.shabbattimes.ui.search.SearchUiState
import il.soulSalttrader.shabbattimes.ui.search.SearchVisibility
import il.soulSalttrader.shabbattimes.useCase.GetLocationSuggestionsUseCase

sealed interface SearchEvent : UiEvent, Reducible<SearchUiState> {
    data class QueryChanged(val newQuery: String) : SearchEvent {
        override val reducer = SearchReducer { state ->
            val query = Input.Value(value = newQuery)
            val text = query.normalizedOrEmpty()

            // Same search text (for example a trailing space, or the echo of a selection):
            // keep the results and start nothing.
            if (text == state.query.normalizedOrEmpty()) {
                state.copy(query = query)
            } else {
                state.copy(
                    query = query,
                    suggestionResults =
                        if (text.length >= GetLocationSuggestionsUseCase.MIN_QUERY_LENGTH) {
                            SearchResultState.Loading
                        } else {
                            SearchResultState.Idle
                        },
                )
            }
        }
    }

    data object QueryCleared : SearchEvent {
        override val reducer = SearchReducer { state ->
            state.copy(
                query = Input.Idle,
                selectedSuggestion = Selection.Idle,
                suggestionResults = SearchResultState.Idle,
            )
        }
    }

    data class SuggestionsLoaded(
        val query: String,
        val suggestions: List<LocationSuggestion>,
    ) : SearchEvent {
        override val reducer = SearchReducer { state ->
            when {
                state.query.normalizedOrEmpty() != query -> state
                suggestions.isEmpty() -> state.copy(suggestionResults = SearchResultState.Empty)
                else -> state.copy(suggestionResults = SearchResultState.Suggestions(suggestions))
            }
        }
    }

    data class SuggestionsLoadFailed(val query: String, val cause: Throwable?) : SearchEvent {
        override val reducer = SearchReducer { state ->
            if (state.query.normalizedOrEmpty() != query) {
                state
            } else {
                state.copy(suggestionResults = SearchResultState.Failure(cause))
            }
        }
    }

    data class SuggestionSelected(val resolvedLocation: ResolvedLocation) : SearchEvent {
        override val reducer = SearchReducer { state ->
            state.copy(
                query = Input.Value(value = resolvedLocation.name),
                selectedSuggestion = Selection.Selected(value = resolvedLocation),
            )
        }
    }

    data class SearchVisibilityChanged(val expanded: Boolean) : SearchEvent {
        override val reducer = SearchReducer { state ->
            state.copy(
                visibility = if (expanded) SearchVisibility.Expanded else SearchVisibility.Collapsed,
            )
        }
    }

    data object SearchCommitted : SearchEvent {
        override val reducer = SearchReducer { state ->
            state.copy(visibility = SearchVisibility.Collapsed)
        }
    }
}
