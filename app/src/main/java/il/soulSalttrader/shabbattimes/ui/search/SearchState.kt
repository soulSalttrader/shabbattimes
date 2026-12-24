package il.soulSalttrader.shabbattimes.ui.search

data class SearchState(
    val results: SearchResultState,
    val hasQuery: Boolean,
    val searchActive: Boolean,
)
