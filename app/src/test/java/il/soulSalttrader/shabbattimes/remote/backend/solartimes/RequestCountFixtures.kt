package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.core.domain.model.CandleLightingOffset
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahCriterion
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import il.soulSalttrader.shabbattimes.telAvivLocation
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import kotlin.math.abs

internal fun threeCards(): List<SavedLocation> =
    listOf(jerusalemLocation(), telAvivLocation(), HalachicTimesFixtures.brno().location)

internal fun ShabbatPreferences.withOtherCandleLightingOffset(): ShabbatPreferences =
    copy(candleLightingOffset = CandleLightingOffset.entries.first { it != candleLightingOffset })

internal fun ShabbatPreferences.withOtherHavdalahOffset(): ShabbatPreferences =
    copy(havdalahCriterion = HavdalahCriterion.entries.first { it != havdalahCriterion })

internal fun SolarTimesQuery.isFor(location: SavedLocation): Boolean =
    abs(coordinates.latitude - location.coordinates.latitude) < 0.001 &&
        abs(coordinates.longitude - location.coordinates.longitude) < 0.001
