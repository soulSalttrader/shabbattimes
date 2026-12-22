package il.soulSalttrader.shabbattimes.model

/** One autocomplete row: the place to save, plus text to tell same-named places apart. Never persisted. */
data class LocationSuggestion(
    val location: ResolvedLocation,
    /** Display-only (the provider's full address). Null when the source has none. */
    val description: String?,
)
