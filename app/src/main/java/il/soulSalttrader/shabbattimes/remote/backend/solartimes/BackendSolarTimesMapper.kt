package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.remote.backend.error.BackendException
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

internal fun BackendSolarTimesResponse.toDomain(): SolarTimes =
    try {
        SolarTimes(
            date = LocalDate.parse(date),
            sunset = sunset?.let(Instant::parse),
            dusk = dusk?.let(Instant::parse),
            nauticalTwilightEnd = nauticalTwilightEnd?.let(Instant::parse),
            zoneOffset = ZoneOffset.ofTotalSeconds(utcOffset * 60),
        )
    } catch (e: DateTimeException) { // includes DateTimeParseException
        throw BackendException.InvalidResponse(e)
    }
