package il.soulSalttrader.shabbattimes.data.preferences

import il.soulSalttrader.shabbattimes.core.domain.model.CandleLightingOffset
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahCriterion
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import il.soulSalttrader.shabbattimes.core.domain.repository.UserPreferencesRepository
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class PersistentUserPreferencesRepository @Inject constructor(
    private val userPreferences: UserPreferences,
) : UserPreferencesRepository {
    override val shabbatPreferences: Flow<ShabbatPreferences> =
        userPreferences.shabbatPreferences()

    override suspend fun setCandleLightingOffset(offset: CandleLightingOffset) =
        userPreferences.setCandleLightingOffset(offset)

    override suspend fun setHavdalahCriterion(criterion: HavdalahCriterion) =
        userPreferences.setHavdalahCriterion(criterion)
}
