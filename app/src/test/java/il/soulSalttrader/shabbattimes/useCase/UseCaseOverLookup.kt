package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import il.soulSalttrader.shabbattimes.settings.solarPosition.SolarDepressionTimeCalculator
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.mockk

internal fun useCaseOver(lookup: SolarTimesLookup) = GetHalachicTimesUseCase(
    solarTimes = lookup,
    shabbatCalendar = HalachicTimesFixtures.calendar,
    havdalahCalculator = mockk<SolarDepressionTimeCalculator>(relaxed = true),
)

/** The single successful result for one location. Fails the test when the load failed. */
internal suspend fun GetHalachicTimesUseCase.halachicTimesOf(
    location: SavedLocation,
    preferences: ShabbatPreferences = HalachicTimesFixtures.preferences(),
): HalachicTimes =
    this(
        locations = listOf(location),
        preferences = preferences,
    ).single().shouldBeInstanceOf<NetworkResult.Success<HalachicTimes>>().data
