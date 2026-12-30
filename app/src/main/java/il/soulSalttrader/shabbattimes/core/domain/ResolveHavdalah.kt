package il.soulSalttrader.shabbattimes.core.domain

import il.soulSalttrader.shabbattimes.core.domain.model.TimeState
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahCriterion
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import il.soulSalttrader.shabbattimes.settings.solarPosition.SolarDepressionTimeCalculator
import java.time.temporal.ChronoUnit

fun SolarTimes.resolveHavdalah(
    preferences: ShabbatPreferences,
    startEvent: SolarTimesQuery,
    havdalahCalculator: SolarDepressionTimeCalculator,
): TimeState {
    val criterion = preferences.havdalahCriterion
    val instant = when (criterion) {
        is HavdalahCriterion.Solar -> havdalahCalculator.eveningTimeForDepression(
            criterion.depression.degrees,
            this,
            startEvent.coordinates.latitude,
            startEvent.coordinates.longitude,
        )
        is HavdalahCriterion.Fixed -> sunset?.plus(criterion.offset.minutes, ChronoUnit.MINUTES)
    }

    return instant?.let { TimeState.Available(it, startEvent.timeZone) } ?: TimeState.Unavailable(criterion)
}
