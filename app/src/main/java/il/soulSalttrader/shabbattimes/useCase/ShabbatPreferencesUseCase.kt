package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import il.soulSalttrader.shabbattimes.data.preferences.UserPreferences
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow

class ShabbatPreferencesUseCase @Inject constructor(
    private val userPreferences: UserPreferences,
) {
    operator fun invoke(): Flow<ShabbatPreferences> = userPreferences.shabbatPreferences()
}
