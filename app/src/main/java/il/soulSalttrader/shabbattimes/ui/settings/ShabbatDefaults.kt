package il.soulSalttrader.shabbattimes.ui.settings

import il.soulSalttrader.shabbattimes.core.domain.model.CandleLightingOffset
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahCriterion
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahSolarDepression
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences

object ShabbatDefaults {
    val PREFERENCES = ShabbatPreferences(
        candleLightingOffset = CandleLightingOffset.MIN_18,
        havdalahCriterion = HavdalahCriterion.Solar(HavdalahSolarDepression.DEG_8_5),
    )
}
