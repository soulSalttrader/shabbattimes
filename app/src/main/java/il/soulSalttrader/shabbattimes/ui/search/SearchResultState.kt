package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.model.LocationSuggestion

sealed interface SearchResultState {
    data object Idle : SearchResultState
    data object Loading : SearchResultState
    data object Empty : SearchResultState
    data class Suggestions(val suggestions: List<LocationSuggestion>) : SearchResultState
    data class Failure(val cause: Throwable? = null) : SearchResultState
}
