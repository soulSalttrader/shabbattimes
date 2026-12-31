package il.soulSalttrader.shabbattimes.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.settings.SettingsItemDisplay
import il.soulSalttrader.shabbattimes.ui.SectionHeader

@Composable
fun AboutSection(
    header: String = stringResource(R.string.settings_about),
    items: List<SettingsItemDisplay>,
) {
    SettingsSection {
        SectionHeader(header)

        items.forEach { item ->
            SettingsItem(
                label = item.label,
                value = item.value,
                onClick = item.onClick,
            )
        }
    }
}
