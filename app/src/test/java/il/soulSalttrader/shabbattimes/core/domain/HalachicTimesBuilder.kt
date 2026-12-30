package il.soulSalttrader.shabbattimes.core.domain

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.core.domain.model.TimeState
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness

internal fun halachicTimes(
    coordinates: Coordinates = Coordinates(latitude = 31.7683, longitude = 35.2137),
    candleLighting: TimeState = TimeState.Unavailable(),
    havdalah: TimeState = TimeState.Unavailable(),
    freshness: Freshness = Freshness.Fresh,
) = HalachicTimes(coordinates, candleLighting, havdalah, freshness)
