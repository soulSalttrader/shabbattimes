package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.model.normalize
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.invalidResponse
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.locationId
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.zoneIdOrNull

/**
 * Drops results the app cannot use.
 * Fails when there were results and none is usable, so a data problem is not shown as "no matches".
 */
internal fun List<BackendAutocompleteResponse>.toDomain(): List<LocationSuggestion> {
    val suggestions = mapNotNull { it.toSuggestionOrNull() }

    if (suggestions.isEmpty() && isNotEmpty()) {
        throw invalidResponse("none of $size results is usable")
    }
    return suggestions
}

private fun BackendAutocompleteResponse.toSuggestionOrNull(): LocationSuggestion? {
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
        throw invalidResponse("coordinates out of range")
    }

    val name = cityName ?: locationName ?: fullAddress ?: return null
    val zone = zoneIdOrNull(timezone) ?: return null
    val coordinates = Coordinates(latitude, longitude).normalize()

    return LocationSuggestion(
        location = ResolvedLocation(
            id = locationId(countryCode, coordinates),
            name = name,
            coordinates = coordinates,
            timeZoneId = zone,
        ),
        description = fullAddress?.takeIf { it != name },
    )
}
