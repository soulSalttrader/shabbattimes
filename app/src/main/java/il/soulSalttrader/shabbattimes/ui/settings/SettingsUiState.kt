package il.soulSalttrader.shabbattimes.ui.settings

import il.soulSalttrader.shabbattimes.model.State
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences

data class SettingsUiState(
    val preferences: ShabbatPreferences = ShabbatDefaults.PREFERENCES,
) : State
