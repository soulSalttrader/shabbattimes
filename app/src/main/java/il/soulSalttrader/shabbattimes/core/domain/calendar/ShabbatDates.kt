package il.soulSalttrader.shabbattimes.core.domain.calendar

import java.time.LocalDate

data class ShabbatDates(
    val candleLighting: LocalDate,
    val havdalah: LocalDate,
)
