package il.soulSalttrader.shabbattimes.ui.search

import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.toResolvedLocation

internal fun jerusalemSuggestion(
    description: String? = "Jerusalem, Jerusalem District, Israel",
) = LocationSuggestion(
    location = jerusalemLocation().toResolvedLocation(),
    description = description,
)
