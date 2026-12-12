package il.soulSalttrader.shabbattimes.remote.backend.solartimes

import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.model.SavedLocation
import il.soulSalttrader.shabbattimes.settings.CandleLightingOffset
import il.soulSalttrader.shabbattimes.settings.HavdalahCriterion
import il.soulSalttrader.shabbattimes.settings.ShabbatPreferences
import il.soulSalttrader.shabbattimes.telAvivLocation
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures

internal fun threeCards(): List<SavedLocation> =
    listOf(jerusalemLocation(), telAvivLocation(), HalachicTimesFixtures.brno().location)

internal fun ShabbatPreferences.withOtherCandleLightingOffset(): ShabbatPreferences =
    copy(candleLightingOffset = CandleLightingOffset.entries.first { it != candleLightingOffset })

internal fun ShabbatPreferences.withOtherHavdalahOffset(): ShabbatPreferences =
    copy(havdalahCriterion = HavdalahCriterion.entries.first { it != havdalahCriterion })
