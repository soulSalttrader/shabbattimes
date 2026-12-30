package il.soulSalttrader.shabbattimes.core.domain.calendar

import java.time.DayOfWeek
import java.time.LocalDate

internal fun LocalDate.nextOrSame(target: DayOfWeek): LocalDate {
    val candidate = with(target)

    return if (candidate.isBefore(this)) candidate.plusWeeks(1) else candidate
}
