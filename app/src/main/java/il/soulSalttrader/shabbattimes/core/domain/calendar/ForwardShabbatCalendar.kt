package il.soulSalttrader.shabbattimes.core.domain.calendar

import jakarta.inject.Inject
import java.time.DayOfWeek
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.toJavaInstant

class ForwardShabbatCalendar @Inject constructor(
    private val clock: Clock,
) : ShabbatCalendar {
    override fun dates(zone: ZoneId): ShabbatDates {
        val today = clock.now().toJavaInstant().atZone(zone).toLocalDate()

        return ShabbatDates(
            candleLighting = today.nextOrSame(DayOfWeek.FRIDAY),
            havdalah = today.nextOrSame(DayOfWeek.SATURDAY),
        )
    }
}
