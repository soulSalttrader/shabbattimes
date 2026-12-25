package il.soulSalttrader.shabbattimes.remote.backend.geocoding.autocomplete

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.LocationSuggestion
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import java.time.ZoneId
import kotlin.math.absoluteValue
import kotlin.math.roundToLong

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

private const val SCALE = 10_000 // 4 decimals
private const val DECIMALS = 4

private fun BackendAutocompleteResponse.toSuggestionOrNull(): LocationSuggestion? {
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
        throw invalidResponse("coordinates out of range")
    }

    val name = cityName ?: locationName ?: fullAddress ?: return null
    // never replaced by the device zone; the id list also excludes fixed offsets
    val zone = timezone.takeIf { it in ZoneId.getAvailableZoneIds() } ?: return null

    val latitudeUnits = latitude.toScaledUnits()
    val longitudeUnits = longitude.toScaledUnits()

    return LocationSuggestion(
        location = ResolvedLocation(
            id = "${countryCode ?: "xx"}:${latitudeUnits.toScaledDecimalString()}:${longitudeUnits.toScaledDecimalString()}",
            name = name,
            coordinates = Coordinates(
                latitude = latitudeUnits.toDouble() / SCALE,
                longitude = longitudeUnits.toDouble() / SCALE,
            ),
            timeZoneId = ZoneId.of(zone),
        ),
        description = fullAddress?.takeIf { it != name },
    )
}

private fun Double.toScaledUnits(): Long = (this * SCALE).roundToLong()

// locale-independent and KMP-compatible, unlike String.format.
private fun Long.toScaledDecimalString(): String {
    val sign = if (this < 0) "-" else ""
    val units = absoluteValue
    return "$sign${units / SCALE}.${(units % SCALE).toString().padStart(DECIMALS, '0')}"
}

private fun invalidResponse(reason: String) = BackendException.InvalidResponse(IllegalStateException(reason))
