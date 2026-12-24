package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.model.LocationSuggestion

data class SearchState(
    val suggestions: List<LocationSuggestion>,
    val hasQuery: Boolean,
    val searchActive: Boolean,
)
