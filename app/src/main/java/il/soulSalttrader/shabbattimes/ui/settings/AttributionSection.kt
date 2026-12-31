package il.soulSalttrader.shabbattimes.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.common.openUrl
import il.soulSalttrader.shabbattimes.settings.SettingsItemDisplay
import il.soulSalttrader.shabbattimes.ui.SectionHeader

@Composable
fun AttributionSection(
    header: String = stringResource(R.string.settings_attribution),
    items: List<SettingsItemDisplay>,
) {
    val context = LocalContext.current

    SettingsSection {
        SectionHeader(header)
        items.forEach { item ->
            SettingsRow(
                onClick = { context.openUrl(item.value) }
            ) {
                Column {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = item.value,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
