package il.soulSalttrader.shabbattimes.core.domain.calendar

import java.time.ZoneId

fun interface ShabbatCalendar {
    fun dates(zone: ZoneId): ShabbatDates
}
