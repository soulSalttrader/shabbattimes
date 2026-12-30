package il.soulSalttrader.shabbattimes.core.domain.calendar

import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures.fridayDate
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures.saturdayDate
import io.mockk.every
import java.time.ZoneId

internal fun ShabbatCalendar.stubWeekendDates(zoneId: ZoneId) {
    every { dates(zoneId) } returns ShabbatDates(fridayDate,saturdayDate)
}
