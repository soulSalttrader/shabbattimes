package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import java.time.ZoneId

internal val PRAGUE_COORDINATES = Coordinates(50.0875, 14.4213)
internal val SEA_COORDINATES = Coordinates(0.0, -30.0)

internal val PRAGUE = ResolvedLocation(
    id = "cz:50.0875:14.4213",
    name = "Prague",
    coordinates = PRAGUE_COORDINATES,
    timeZoneId = ZoneId.of("Europe/Prague"),
)

internal fun savedLocation(id: String) = SavedLocation(
    id = id,
    name = id,
    coordinates = PRAGUE_COORDINATES,
    timeZoneId = ZoneId.of("Europe/Prague"),
)
