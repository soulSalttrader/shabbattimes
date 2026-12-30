package il.soulSalttrader.shabbattimes.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import il.soulSalttrader.shabbattimes.settings.SettingsItemDisplay
import il.soulSalttrader.shabbattimes.core.domain.model.CandleLightingOffset
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahCriterion
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences

@Composable
fun SettingsContent(
    aboutItems: List<SettingsItemDisplay>,
    attributions: List<SettingsItemDisplay>,
    preferences: ShabbatPreferences,
    onCandleOffsetChange: (CandleLightingOffset) -> Unit,
    onHavdalahCriterionChange: (HavdalahCriterion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        TraditionSection(
            preferences = preferences,
            onCandleOffsetChange = onCandleOffsetChange,
            onHavdalahCriterionChange = onHavdalahCriterionChange,
        )
        HorizontalDivider()
        AboutSection(items = aboutItems)
        HorizontalDivider()
        AttributionSection(items = attributions)
        HorizontalDivider()
        SupportSection()
    }
}
