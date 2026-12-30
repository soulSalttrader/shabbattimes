package il.soulSalttrader.shabbattimes

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.HalachicTimesDisplay
import il.soulSalttrader.shabbattimes.model.LocationStatus
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.model.ShabbatEntry
import il.soulSalttrader.shabbattimes.core.domain.model.TimeState
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

fun jerusalemLocation(id: String = "id_1") = SavedLocation(
    id = id,
    name = "Jerusalem",
    coordinates = Coordinates(31.7683, 35.2137),
    timeZoneId = ZoneId.of("Asia/Jerusalem"),
)

fun telAvivLocation(id: String = "id_2") = SavedLocation(
    id = id,
    name = "Tel Aviv",
    coordinates = Coordinates(32.0853, 34.7818),
    timeZoneId = ZoneId.of("Asia/Tel_Aviv"),
)

fun brnoLocation() = SavedLocation(
    id = "id_3",
    name = "Brno",
    coordinates = Coordinates(49.1951, 16.6068),
    timeZoneId = ZoneId.of("Europe/Prague"),
)

fun gpsLocation() = SavedLocation(
    id = SavedLocation.GPS_ID,
    name = "Current Location",
    coordinates = Coordinates(0.0, 0.0),
    timeZoneId = ZoneId.systemDefault(),
)

private fun available(
    time: LocalTime,
    date: LocalDate,
    zone: ZoneId = ZoneId.of("Asia/Jerusalem"),
) = TimeState.Available(
    instant = date.atTime(time).atZone(zone).toInstant(),
    zone = zone,
)

val jerusalemEntry = ShabbatEntry(
    location = jerusalemLocation(),
    times = HalachicTimesDisplay(
        coordinates = jerusalemLocation().coordinates,
        candleLighting = available(
            LocalTime.of(18, 45),
            LocalDate.of(2026, 6, 19),
        ),
        havdalah = available(
            LocalTime.of(20, 12),
            LocalDate.of(2026, 6, 20),
        ),
    ),
    status = LocationStatus.Nearby(1.0),
)

val telAvivEntry = ShabbatEntry(
    location = telAvivLocation(),
    times = HalachicTimesDisplay(
        coordinates = telAvivLocation().coordinates,
        candleLighting = available(
            time = LocalTime.of(20, 0, 5),
            date = LocalDate.of(2026, 6, 19),
        ),
        havdalah = available(
            time = LocalTime.of(21, 30),
            date = LocalDate.of(2026, 6, 20),
        ),
    ),
    status = LocationStatus.Nearby(2.0),
)

val brnoEntry = ShabbatEntry(
    location = brnoLocation(),
    times = HalachicTimesDisplay(
        coordinates = brnoLocation().coordinates,
        candleLighting = available(
            time = LocalTime.of(16, 10),
            date = LocalDate.of(2026, 12, 18),
        ),
        havdalah = available(
            time = LocalTime.of(17, 0, 5),
            date = LocalDate.of(2026, 12, 19),
        ),
    ),
    status = LocationStatus.Nearby(3.0),
)

val gpsEntry = ShabbatEntry(
    location = gpsLocation(),
    times = HalachicTimesDisplay(
        coordinates = gpsLocation().coordinates,
        candleLighting = available(
            time = LocalTime.of(16, 10),
            date = LocalDate.of(2026, 12, 18),
        ),
        havdalah = available(
            time = LocalTime.of(17, 0, 5),
            date = LocalDate.of(2026, 12, 19),
        ),
    ),
    status = LocationStatus.Current,
)

fun SavedLocation.toResolvedLocation() = ResolvedLocation(
    id = id,
    name = name,
    coordinates = coordinates,
    timeZoneId = timeZoneId,
)
