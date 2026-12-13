package il.soulSalttrader.shabbattimes.core.date

import il.soulSalttrader.shabbattimes.model.ShabbatCalendar
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import io.mockk.every

internal fun ShabbatCalendar.stubWeekendDates() {
    every { upcomingCandleLightingDate() } returns HalachicTimesFixtures.fridayDate
    every { upcomingHavdalahDate() } returns HalachicTimesFixtures.saturdayDate
}
