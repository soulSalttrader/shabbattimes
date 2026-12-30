package il.soulSalttrader.shabbattimes.core.domain.calendar

import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Instant

class ForwardShabbatCalendarTest : FunSpec({
    val jerusalem = ZoneId.of("Asia/Jerusalem")
    val newYork = ZoneId.of("America/New_York")

    fun calendarAt(instant: String) = ForwardShabbatCalendar(MutableClock(Instant.parse(instant)))

    fun shabbatOfJanuary(friday: Int, havdalah: Int = friday + 1) = ShabbatDates(
        candleLighting = LocalDate.of(2027, 1, friday),
        havdalah = LocalDate.of(2027, 1, havdalah),
    )

    context("day of week") {
        test("should return the coming Shabbat on a weekday") {
            calendarAt("2026-12-29T12:00:00Z").dates(jerusalem) shouldBe shabbatOfJanuary(1)
        }

        test("should return today's candle lighting on Friday") {
            calendarAt("2027-01-01T10:00:00Z").dates(jerusalem) shouldBe shabbatOfJanuary(1)
        }

        test("should return next week's candle lighting and today's Havdalah on Saturday") {
            calendarAt("2027-01-02T10:00:00Z").dates(jerusalem) shouldBe shabbatOfJanuary(8, 2)
        }

        test("should move to next week on Sunday") {
            calendarAt("2027-01-03T10:00:00Z").dates(jerusalem) shouldBe shabbatOfJanuary(8)
        }
    }

    context("location zone") {
        // Sunday 01:00 in Jerusalem, Saturday 18:00 in New York
        val calendar = calendarAt("2027-01-02T23:00:00Z")

        test("should return next week's dates where it is already Sunday") {
            calendar.dates(jerusalem) shouldBe shabbatOfJanuary(8)
        }

        test("should return next week's candle lighting and today's Havdalah where it is still Saturday") {
            calendar.dates(newYork) shouldBe shabbatOfJanuary(8, 2)
        }
    }
})
