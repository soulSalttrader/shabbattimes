package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.model.normalize
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.invalidResponse
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.locationId
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.zoneIdOrNull

/**
 * Null means no place.
 * The response coordinates only identify the city.
 * */
internal fun List<BackendReverseResponse>.toDomain(requested: Coordinates): ResolvedLocation? {
    if (isEmpty()) return null
    if (any { it.latitude !in -90.0..90.0 || it.longitude !in -180.0..180.0 }) {
        throw invalidResponse("coordinates out of range")
    }

    return firstNotNullOfOrNull { it.toResolvedOrNull(requested) }
        ?: throw invalidResponse("none of $size results is usable")
}

private fun BackendReverseResponse.toResolvedOrNull(requested: Coordinates): ResolvedLocation? {
    val name = cityName ?: locationName ?: fullAddress ?: return null
    val zone = zoneIdOrNull(timezone) ?: return null

    return ResolvedLocation(
        id = locationId(countryCode, Coordinates(latitude, longitude).normalize()),
        name = name,
        coordinates = requested,
        timeZoneId = zone,
    )
}
