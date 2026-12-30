package il.soulSalttrader.shabbattimes.ui.viewModel

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.common.userMessage
import il.soulSalttrader.shabbattimes.infrastructure.location.GpsLocationRepository
import il.soulSalttrader.shabbattimes.settings.OneTimeMessageTracker
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.ui.event.GpsEvent
import il.soulSalttrader.shabbattimes.ui.event.UiEvent
import il.soulSalttrader.shabbattimes.ui.gps.GpsResultState
import il.soulSalttrader.shabbattimes.ui.gps.GpsUiState
import il.soulSalttrader.shabbattimes.useCase.ClearGpsLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.GpsRefreshRequests
import il.soulSalttrader.shabbattimes.useCase.ResolveGpsLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.UpdateCurrentLocationUseCase
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel
class GpsViewModel @Inject constructor(
    private val updateCurrentLocationUseCase: UpdateCurrentLocationUseCase,
    private val clearGpsLocationUseCase: ClearGpsLocationUseCase,
    private val gpsLocationRepository: GpsLocationRepository,
    private val gpsRefreshRequests: GpsRefreshRequests,
    resolveGpsLocationUseCase: ResolveGpsLocationUseCase,
    oneTimeMessageTracker: OneTimeMessageTracker,
) : BaseViewModel(oneTimeMessageTracker) {

    private val _state: MutableStateFlow<GpsUiState> = MutableStateFlow(GpsUiState())

    private var noPlaceAnnounced = false

    val state: StateFlow<GpsUiState> = resolveGpsLocationUseCase()
        .onEach { resultState -> handleResult(resultState) }
        .catch { cause ->
            emitEffect(UiEffect.ShowToast(cause.userMessage()))
            emit(GpsResultState.Failure(cause))
        }
        .map { GpsUiState(gpsResult = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GpsUiState(),
        )

    fun dispatch(event: UiEvent) {
        _state.updateAndGet { current ->
            when (event) {
                is GpsEvent -> event.reducer reduce current
                else -> current
            }
        }

        when (event) {
            is GpsEvent.GpsLocationRequested -> {
                noPlaceAnnounced = false // the user asked, so answer again
                gpsRefreshRequests.request()
                viewModelScope.launch { gpsLocationRepository.fetchLastKnownLocation() }
            }
            else -> Unit
        }
    }

    private suspend fun handleResult(result: GpsResultState) {
        when (result) {
            is GpsResultState.Resolved -> {
                noPlaceAnnounced = false
                updateCurrentLocationUseCase(result.location)
            }

            GpsResultState.NoPlace -> {
                clearGpsLocationUseCase()
                if (!noPlaceAnnounced) {
                    noPlaceAnnounced = true
                    emitEffect(UiEffect.ShowToast(UiText.Resource(R.string.location_gps_no_place)))
                }
            }

            GpsResultState.Idle,
            GpsResultState.Loading,
            is GpsResultState.Failure -> Unit
        }
    }
}
