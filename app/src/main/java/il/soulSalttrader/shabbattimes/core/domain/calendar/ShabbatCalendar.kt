package il.soulSalttrader.shabbattimes.core.domain.calendar

import java.time.LocalDate

interface ShabbatCalendar {
    fun upcomingCandleLightingDate(): LocalDate
    fun upcomingHavdalahDate(): LocalDate
}
