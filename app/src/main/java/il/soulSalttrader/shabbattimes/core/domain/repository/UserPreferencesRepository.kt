package il.soulSalttrader.shabbattimes.core.domain.repository

import il.soulSalttrader.shabbattimes.core.domain.model.CandleLightingOffset
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahCriterion
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val shabbatPreferences: Flow<ShabbatPreferences>
    suspend fun setCandleLightingOffset(offset: CandleLightingOffset)
    suspend fun setHavdalahCriterion(criterion: HavdalahCriterion)
}
