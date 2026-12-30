package il.soulSalttrader.shabbattimes.core.domain.calendar

import jakarta.inject.Inject
import java.time.DayOfWeek
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.toJavaInstant

class NearestShabbatCalendar @Inject constructor(
    private val clock: Clock,
) : ShabbatCalendar {
    override fun dates(zone: ZoneId): ShabbatDates {
        val today = clock.now().toJavaInstant().atZone(zone).toLocalDate()

        val friday = when (today.dayOfWeek) {
            DayOfWeek.SATURDAY -> today.minusDays(1)
            else -> today.nextOrSame(DayOfWeek.FRIDAY)
        }

        return ShabbatDates(candleLighting = friday, havdalah = friday.plusDays(1))
    }
}
