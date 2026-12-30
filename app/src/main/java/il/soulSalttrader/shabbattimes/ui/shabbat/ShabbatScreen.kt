package il.soulSalttrader.shabbattimes.ui.shabbat

import android.Manifest
import androidx.annotation.RequiresPermission
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import il.soulSalttrader.shabbattimes.core.ui.RefreshConfig
import il.soulSalttrader.shabbattimes.model.LocationStatus
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.model.ShabbatEntry
import il.soulSalttrader.shabbattimes.model.ShabbatResultState
import il.soulSalttrader.shabbattimes.ui.LoadingScreen
import il.soulSalttrader.shabbattimes.ui.effect.handleUiEffect
import il.soulSalttrader.shabbattimes.ui.event.GpsEvent
import il.soulSalttrader.shabbattimes.ui.event.PermissionEvent
import il.soulSalttrader.shabbattimes.ui.event.ShabbatEvent
import il.soulSalttrader.shabbattimes.ui.gps.toLocationStatus
import il.soulSalttrader.shabbattimes.ui.permission.HandlePermissions
import il.soulSalttrader.shabbattimes.ui.permission.PermissionDialogs
import il.soulSalttrader.shabbattimes.ui.permission.dispatchCardAction
import il.soulSalttrader.shabbattimes.ui.reorderable.SwipeConfig
import il.soulSalttrader.shabbattimes.ui.reorderable.SwipeState
import il.soulSalttrader.shabbattimes.ui.search.SearchConfig
import il.soulSalttrader.shabbattimes.ui.search.default
import il.soulSalttrader.shabbattimes.ui.viewModel.GpsViewModel
import il.soulSalttrader.shabbattimes.ui.viewModel.PermissionViewModel
import il.soulSalttrader.shabbattimes.ui.viewModel.SearchViewModel
import il.soulSalttrader.shabbattimes.ui.viewModel.ShabbatViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.merge

@RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
@Composable
fun ShabbatScreen(snackbarHostState: SnackbarHostState) {
    val shabbatViewModel: ShabbatViewModel = hiltViewModel()
    val shabbatState by shabbatViewModel.state.collectAsStateWithLifecycle()

    val gpsViewMode: GpsViewModel = hiltViewModel()
    val gpsUiState by gpsViewMode.state.collectAsStateWithLifecycle()

    val searchViewModel: SearchViewModel = hiltViewModel()
    val searchUiState by searchViewModel.state.collectAsStateWithLifecycle()

    val permissionViewModel: PermissionViewModel = hiltViewModel()
    val permissionUiState by permissionViewModel.state.collectAsStateWithLifecycle()

    var returnedFromSettings by rememberSaveable { mutableStateOf(false) }

    HandlePermissions(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
        returnedFromSettings = returnedFromSettings,
        onSettingsHandled = { returnedFromSettings = false },
        permissionState = permissionUiState,
        dispatch = permissionViewModel::dispatch,
    )

    PermissionDialogs(
        permissionState = permissionUiState,
        onOpenSettings = { returnedFromSettings = true },
        dispatch = permissionViewModel::dispatch,
    )

    val context = LocalContext.current

    val onCardClick = {
        when (permissionUiState.permission.dispatchCardAction()) {
            CardAction.OpenGpsSearch -> gpsViewMode.dispatch(GpsEvent.GpsLocationRequested)
            CardAction.ShowDeniedPermanently -> {
                permissionViewModel.dispatch(PermissionEvent.TappedCardDeniedPermanently)
            }
            CardAction.ShowDeniedRationale -> permissionViewModel.dispatch(PermissionEvent.TappedCardDenied)
            CardAction.PermissionRequested -> permissionViewModel.dispatch(PermissionEvent.PermissionRequested)
            CardAction.None -> Unit
        }
    }

    val searchConfig = SearchConfig(
        state = searchUiState.default(),
        action = searchViewModel.default(),
    )

    when (val entries = shabbatState.shabbat) {
        is ShabbatResultState.Idle -> LoadingScreen()

        is ShabbatResultState.Loading -> LoadingScreen()

        is ShabbatResultState.Empty -> {
            ShabbatContent(
                items = listOf(
                    ShabbatEntry(
                        location = SavedLocation.empty(),
                        times = null,
                        status = gpsUiState.gpsResult.toLocationStatus(permissionUiState.permission),
                    ),
                ).toImmutableList(),
                isDraggable = false,
                searchConfig = searchConfig,
                onClick = onCardClick,
            )
        }

        is ShabbatResultState.Ready -> {
            ShabbatContent(
                items = entries.entries,
                swipeConfig = SwipeConfig(toLeft = SwipeState.Delete) { item ->
                    shabbatViewModel.dispatch(
                        ShabbatEvent.LocationDeleted(
                            savedLocation = item.location,
                            isCurrent = item.status == LocationStatus.Current,
                        ),
                    )
                },
                searchConfig = searchConfig,
                refreshConfig = RefreshConfig(
                    isRefreshing = shabbatState.isRefreshing,
                    onRefresh = { shabbatViewModel.dispatch(ShabbatEvent.RefreshRequested) },
                ),
                onClick = onCardClick,
                onReorder = { from, to ->
                    shabbatViewModel.dispatch(
                        ShabbatEvent.ReorderLocations(from = from, to = to),
                    )
                },
            )
        }
    }

    LaunchedEffect(Unit) {
        merge(
            shabbatViewModel.effects,
            searchViewModel.effects,
            permissionViewModel.effects,
        ).collect { effect -> handleUiEffect(effect, context, snackbarHostState) }
    }
}
