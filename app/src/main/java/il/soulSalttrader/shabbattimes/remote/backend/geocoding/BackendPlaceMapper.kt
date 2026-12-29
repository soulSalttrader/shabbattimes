package il.soulSalttrader.shabbattimes.remote.backend.geocoding

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import java.time.ZoneId
import kotlin.math.absoluteValue
import kotlin.math.roundToLong

private const val SCALE = 10_000 // 4 decimals
private const val DECIMALS = 4

internal fun locationId(countryCode: String?, coordinates: Coordinates): String =
    "${countryCode ?: "xx"}:${coordinates.latitude.toIdText()}:${coordinates.longitude.toIdText()}"

// never replaced by the device zone; the id list also excludes fixed offsets
internal fun zoneIdOrNull(id: String): ZoneId? =
    id.takeIf { it in ZoneId.getAvailableZoneIds() }?.let { ZoneId.of(it) }

internal fun invalidResponse(reason: String) =
    BackendException.InvalidResponse(IllegalStateException(reason))

// locale-independent and KMP-compatible, unlike String.format
private fun Double.toIdText(): String {
    val scaled = (this * SCALE).roundToLong()
    val sign = if (scaled < 0) "-" else ""
    val units = scaled.absoluteValue
    return "$sign${units / SCALE}.${(units % SCALE).toString().padStart(DECIMALS, '0')}"
}
