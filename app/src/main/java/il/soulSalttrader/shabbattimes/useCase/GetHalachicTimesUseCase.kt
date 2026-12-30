package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.common.suspendRunCatching
import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.model.SavedLocation
import il.soulSalttrader.shabbattimes.core.domain.calendar.ShabbatCalendar
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.model.resolveCandleLighting
import il.soulSalttrader.shabbattimes.model.resolveHavdalah
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.network.getOrThrow
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.worstOf
import il.soulSalttrader.shabbattimes.settings.ShabbatPreferences
import il.soulSalttrader.shabbattimes.settings.solarPosition.SolarDepressionTimeCalculator
import jakarta.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class GetHalachicTimesUseCase @Inject constructor(
    private val solarTimes: SolarTimesLookup,
    private val shabbatCalendar: ShabbatCalendar,
    private val havdalahCalculator: SolarDepressionTimeCalculator,
) {
    suspend operator fun invoke(
        locations: List<SavedLocation>,
        preferences: ShabbatPreferences,
    ): List<NetworkResult<HalachicTimes>> =
        coroutineScope {
            locations.map { location ->
                async {
                    getHalachicTimes(
                        preferences = preferences,
                        startEvent = SolarTimesQuery(
                            date = shabbatCalendar.upcomingCandleLightingDate(),
                            coordinates = location.coordinates,
                            timeZone = location.timeZoneId,
                        ),
                        endEvent = SolarTimesQuery(
                            date = shabbatCalendar.upcomingHavdalahDate(),
                            coordinates = location.coordinates,
                            timeZone = location.timeZoneId,
                        ),
                    )
                }
            }.awaitAll()
        }

    private suspend fun getHalachicTimes(
        preferences: ShabbatPreferences,
        startEvent: SolarTimesQuery,
        endEvent: SolarTimesQuery,
    ): NetworkResult<HalachicTimes> = suspendRunCatching {
        coroutineScope {
            awaitAll(
                async { solarTimes.lookUp(startEvent) },
                async { solarTimes.lookUp(endEvent) },
            ).map { it.getOrThrow() }
        }
    }.fold(
        onSuccess = { (start, end) ->
            val candleLightingState = start.value.resolveCandleLighting(preferences)
            val havdalahState = end.value.resolveHavdalah(preferences, startEvent, havdalahCalculator)

            NetworkResult.Success(
                HalachicTimes(
                    coordinates = startEvent.coordinates,
                    candleLighting = candleLightingState,
                    havdalah = havdalahState,
                    freshness = worstOf(start.freshness, end.freshness),
                ),
            )
        },
        onFailure = { cause -> NetworkResult.Failure(cause) },
    )
}
