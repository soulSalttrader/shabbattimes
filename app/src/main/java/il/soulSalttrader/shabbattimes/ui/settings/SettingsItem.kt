package il.soulSalttrader.shabbattimes.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun SettingsItem(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    SettingsRow(onClick = onClick) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = when (onClick != null) {
                true -> MaterialTheme.colorScheme.primary
                false -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
