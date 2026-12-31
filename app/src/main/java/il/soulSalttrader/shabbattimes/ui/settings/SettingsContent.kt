package il.soulSalttrader.shabbattimes.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import il.soulSalttrader.shabbattimes.core.domain.model.CandleLightingOffset
import il.soulSalttrader.shabbattimes.core.domain.model.HavdalahCriterion
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import il.soulSalttrader.shabbattimes.settings.SettingsItemDisplay

@Composable
fun SettingsContent(
    aboutItems: List<SettingsItemDisplay>,
    attributions: List<SettingsItemDisplay>,
    preferences: ShabbatPreferences,
    onCandleOffsetChange: (CandleLightingOffset) -> Unit,
    onHavdalahCriterionChange: (HavdalahCriterion) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        item {
            TraditionSection(
                preferences = preferences,
                onCandleOffsetChange = onCandleOffsetChange,
                onHavdalahCriterionChange = onHavdalahCriterionChange,
            )
        }

        item { HorizontalDivider() }
        item { AboutSection(items = aboutItems) }
        item { HorizontalDivider() }
        item { AttributionSection(items = attributions) }
        item { HorizontalDivider() }
        item { SupportSection() }
    }
}
