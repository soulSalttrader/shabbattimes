package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.calendar.ShabbatCalendar
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.model.TimeState
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.asFreshLookup
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository
import il.soulSalttrader.shabbattimes.settings.CandleLightingOffset
import il.soulSalttrader.shabbattimes.settings.HavdalahCriterion
import il.soulSalttrader.shabbattimes.settings.HavdalahFixedOffset
import il.soulSalttrader.shabbattimes.settings.HavdalahSolarDepression
import il.soulSalttrader.shabbattimes.settings.ShabbatPreferences
import il.soulSalttrader.shabbattimes.settings.solarPosition.SolarDepressionTimeCalculator
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal object HalachicTimesFixtures {
    val fridayDate: LocalDate = LocalDate.of(2026, 12, 4)
    val saturdayDate: LocalDate = LocalDate.of(2026, 12, 5)

    val calendar: ShabbatCalendar = object : ShabbatCalendar {
        override fun upcomingCandleLightingDate(): LocalDate = fridayDate
        override fun upcomingHavdalahDate(): LocalDate = saturdayDate
    }

    val fixedHavdalah = HavdalahCriterion.Fixed(offset = HavdalahFixedOffset.RABBEINU_TAM_72)
    val solarHavdalah = HavdalahCriterion.Solar(depression = HavdalahSolarDepression.DEG_8_5)

    // ADAPT
    fun preferences(
        candleLightingOffset: CandleLightingOffset = CandleLightingOffset.MIN_10,
        havdalahCriterion: HavdalahCriterion = fixedHavdalah,
    ) = ShabbatPreferences(
        candleLightingOffset = candleLightingOffset,
        havdalahCriterion = havdalahCriterion,
    )

    fun solarTimes(sunsetAt: Instant?, offset: ZoneOffset): SolarTimes = mockk<SolarTimes> {
        every { sunset } returns sunsetAt
        every { zoneOffset } returns offset
    }

    class LocationFixture(
        val location: SavedLocation,
        fridaySunset: Instant?,
        saturdaySunset: Instant?,
        zoneOffset: ZoneOffset,
    ) {
        val startQuery = SolarTimesQuery(
            date = fridayDate,
            coordinates = location.coordinates,
            timeZone = location.timeZoneId,
        )
        val endQuery = SolarTimesQuery(
            date = saturdayDate,
            coordinates = location.coordinates,
            timeZone = location.timeZoneId,
        )
        val startSolar: SolarTimes = solarTimes(fridaySunset, zoneOffset)
        val endSolar: SolarTimes = solarTimes(saturdaySunset, zoneOffset)
    }

    fun Instant?.toTimeState(zoneOffset: ZoneOffset): TimeState =
        this?.atZone(zoneOffset)?.let { dateTime ->
            TimeState.Available(
                time = dateTime.toLocalTime(),
                date = dateTime.toLocalDate(),
            )
        } ?: TimeState.Unavailable()

    fun brno(
        fridaySunset: Instant? = Instant.parse("2026-12-04T14:52:00Z"),
        saturdaySunset: Instant? = Instant.parse("2026-12-05T14:52:00Z"),
    ) = LocationFixture(
        location = SavedLocation(
            id = "1",
            name = "Brno",
            coordinates = Coordinates(latitude = 49.1951, longitude = 16.6068),
            timeZoneId = ZoneId.of("Europe/Prague"),
        ),
        fridaySunset = fridaySunset,
        saturdaySunset = saturdaySunset,
        zoneOffset = ZoneOffset.ofHours(1),
    )

    fun jerusalem() = LocationFixture(
        location = SavedLocation(
            id = "2",
            name = "Jerusalem",
            coordinates = Coordinates(latitude = 31.7683, longitude = 35.2137),
            timeZoneId = ZoneId.of("Asia/Jerusalem"),
        ),
        fridaySunset = Instant.parse("2026-12-04T14:36:00Z"),
        saturdaySunset = Instant.parse("2026-12-05T14:36:00Z"),
        zoneOffset = ZoneOffset.ofHours(2),
    )

    fun longyearbyen() = LocationFixture(
        location = SavedLocation(
            id = "2",
            name = "Longyearbyen",
            coordinates = Coordinates(latitude = 78.2232, longitude = 15.6267),
            timeZoneId = ZoneId.of("Arctic/Longyearbyen"),
        ),
        fridaySunset = null,
        saturdaySunset = null,
        zoneOffset = ZoneOffset.ofHours(1),
    )

    fun amundsenScott() = LocationFixture(
        location = SavedLocation(
            id = "3",
            name = "Amundsen–Scott",
            coordinates = Coordinates(latitude = -90.0000, longitude = 0.0000),
            timeZoneId = ZoneId.of("Antarctica/South_Pole"),
        ),
        fridaySunset = null,
        saturdaySunset = null,
        zoneOffset = ZoneOffset.ofHours(13),
    )

}

internal class UseCaseHarness {
    val repository: SolarTimesRepository = mockk()
    val calculator: SolarDepressionTimeCalculator = mockk()

    val useCase = GetHalachicTimesUseCase(
        solarTimes = repository.asFreshLookup(),
        shabbatCalendar = HalachicTimesFixtures.calendar,
        havdalahCalculator = calculator,
    )

    fun givenSolarTimes(query: SolarTimesQuery, result: NetworkResult<SolarTimes>) {
        coEvery { repository.getSolarTimes(query) } returns result
    }

    fun givenSolarTimesAvailableFor(vararg fixtures: HalachicTimesFixtures.LocationFixture) {
        fixtures.forEach { fixture ->
            givenSolarTimes(fixture.startQuery, NetworkResult.Success(fixture.startSolar))
            givenSolarTimes(fixture.endQuery, NetworkResult.Success(fixture.endSolar))
        }
    }
}

internal fun Throwable.causeChain(): List<Throwable> = generateSequence(this) { it.cause }.take(32).toList()
