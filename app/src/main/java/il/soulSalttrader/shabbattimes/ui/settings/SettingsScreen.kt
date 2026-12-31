package il.soulSalttrader.shabbattimes.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import il.soulSalttrader.shabbattimes.BuildConfig
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.common.openEmail
import il.soulSalttrader.shabbattimes.settings.SettingsItemDisplay
import il.soulSalttrader.shabbattimes.ui.attribution.DataAttributions
import il.soulSalttrader.shabbattimes.ui.event.SettingsEvent
import il.soulSalttrader.shabbattimes.ui.viewModel.SettingsViewModel

@Composable
fun SettingsScreen() {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val settingsUiState by settingsViewModel.state.collectAsStateWithLifecycle()

    val contactEmail = stringResource(R.string.settings_contact_email)
    val appName = stringResource(R.string.app_name)
    val context = LocalContext.current

    val aboutItems = listOf(
        SettingsItemDisplay(
            label = stringResource(R.string.settings_version),
            value = BuildConfig.VERSION_NAME,
        ),
        SettingsItemDisplay(
            label = stringResource(R.string.settings_developer),
            value = stringResource(R.string.settings_developer_name),
        ),
        SettingsItemDisplay(
            label = stringResource(R.string.settings_contact),
            value = stringResource(R.string.settings_contact_email),
            onClick = {
                context.openEmail(email = contactEmail, subject = appName)
            },
        ),
    )

    val attributions = DataAttributions.all.map { attribution ->
        SettingsItemDisplay(
            label = attribution.text,
            value = attribution.url,
        )
    }

    SettingsContent(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        aboutItems = aboutItems,
        attributions = attributions,
        preferences = settingsUiState.preferences,
        onCandleOffsetChange = { candleLightningOffset ->
            settingsViewModel.dispatch(
                SettingsEvent.SetCandleLightingOffset(candleLightningOffset),
            )
        },
        onHavdalahCriterionChange = { havdalahCriterion ->
            settingsViewModel.dispatch(
                SettingsEvent.SetHavdalahCriterion(havdalahCriterion),
            )
        },
    )
}
