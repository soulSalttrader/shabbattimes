package il.soulSalttrader.shabbattimes.core.domain

import il.soulSalttrader.shabbattimes.core.domain.model.TimeState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SolarTimeResolversTest : FunSpec({
    context("an available time") {
        val instant = Instant.parse("2027-01-01T23:30:00Z")

        test("should derive the date and time in its zone") {
            val state = TimeState.Available(instant, ZoneId.of("Asia/Jerusalem"))

            state.date shouldBe LocalDate.of(2027, 1, 2)
            state.time shouldBe LocalTime.of(1, 30)
        }

        test("should keep the same instant in another zone") {
            val state = TimeState.Available(instant, ZoneId.of("America/New_York"))

            state.instant shouldBe instant
            state.date shouldBe LocalDate.of(2027, 1, 1)
            state.time shouldBe LocalTime.of(18, 30)
        }
    }
})
