package il.soulSalttrader.shabbattimes.core.domain

import il.soulSalttrader.shabbattimes.core.domain.model.TimeState
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import java.time.ZoneId
import java.time.temporal.ChronoUnit

fun SolarTimes.resolveCandleLighting(
    preferences: ShabbatPreferences,
    zone: ZoneId,
): TimeState {
    val offset = preferences.candleLightingOffset
    val instant = sunset?.minus(offset.minutes, ChronoUnit.MINUTES)
    return instant?.let { TimeState.Available(it, zone) } ?: TimeState.Unavailable(offset)
}
