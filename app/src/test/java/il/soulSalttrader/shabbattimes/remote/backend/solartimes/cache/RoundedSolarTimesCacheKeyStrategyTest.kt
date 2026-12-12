package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.ZoneId

class RoundedSolarTimesCacheKeyStrategyTest : FunSpec({
    val strategy = RoundedSolarTimesCacheKeyStrategy(decimals = 3)

    context("the key value") {
        test("should be equal for equal queries") {
            strategy.keyFor(solarTimesQuery()).value shouldBe strategy.keyFor(solarTimesQuery()).value
        }

        test("should be equal for coordinates in the same cell") {
            val a = strategy.keyFor(solarTimesQuery(coordinates = Coordinates(49.1951, 16.6068)))
            val b = strategy.keyFor(solarTimesQuery(coordinates = Coordinates(49.1949, 16.6071)))

            a.value shouldBe b.value
        }

        mapOf(
            "cell" to solarTimesQuery(coordinates = Coordinates(49.1961, 16.6068)),
            "date" to solarTimesQuery(date = HalachicTimesFixtures.saturdayDate),
            "time zone" to solarTimesQuery(timeZone = ZoneId.of("Europe/Berlin")),
        ).forEach { (what, other) ->
            test("should differ for another $what") {
                strategy.keyFor(other).value shouldNotBe strategy.keyFor(solarTimesQuery()).value
            }
        }

        test("should differ between precisions") {
            RoundedSolarTimesCacheKeyStrategy(decimals = 2).keyFor(solarTimesQuery()).value shouldNotBe
                strategy.keyFor(solarTimesQuery()).value
        }
    }

    context("the key contents") {
        test("should carry the cell center instead of the requested coordinates") {
            strategy.keyFor(solarTimesQuery()).coordinates shouldBe Coordinates(49.195, 16.607)
        }

        test("should use the precision it was built with") {
            RoundedSolarTimesCacheKeyStrategy(decimals = 2).keyFor(solarTimesQuery()).coordinates shouldBe
                Coordinates(49.2, 16.61)
        }

        test("should carry the date and the time zone of the query") {
            val query = solarTimesQuery(
                date = HalachicTimesFixtures.saturdayDate,
                timeZone = ZoneId.of("Asia/Jerusalem"),
            )

            val key = strategy.keyFor(query)

            key.date shouldBe query.date
            key.timeZone shouldBe query.timeZone
        }

        test("should keep the center a valid coordinate next to the poles and the antimeridian") {
            val key = RoundedSolarTimesCacheKeyStrategy(decimals = 2)
                .keyFor(solarTimesQuery(coordinates = Coordinates(89.996, 179.996)))

            key.coordinates shouldBe Coordinates(90.0, 180.0)
        }
    }

    context("construction") {
        test("should reject a precision outside the grid range") {
            shouldThrow<IllegalArgumentException> { RoundedSolarTimesCacheKeyStrategy(decimals = 6) }
        }
    }
})
