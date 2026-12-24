package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.ui.normalizedOrEmpty

fun SearchUiState.isSearchActive(): Boolean = visibility == SearchVisibility.Expanded

fun SearchUiState.hasQuery(): Boolean = query.normalizedOrEmpty().isNotEmpty()

fun SearchUiState.default() = SearchState(
    results = suggestionResults,
    hasQuery = hasQuery(),
    searchActive = isSearchActive(),
)
