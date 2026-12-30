package il.soulSalttrader.shabbattimes.core.domain.calendar

import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import io.mockk.every

internal fun ShabbatCalendar.stubWeekendDates() {
    every { upcomingCandleLightingDate() } returns HalachicTimesFixtures.fridayDate
    every { upcomingHavdalahDate() } returns HalachicTimesFixtures.saturdayDate
}
