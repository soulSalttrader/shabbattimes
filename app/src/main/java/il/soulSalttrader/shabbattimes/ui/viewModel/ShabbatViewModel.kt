package il.soulSalttrader.shabbattimes.ui.viewModel

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.common.pairwise
import il.soulSalttrader.shabbattimes.common.userMessage
import il.soulSalttrader.shabbattimes.di.InMemory
import il.soulSalttrader.shabbattimes.di.Persisted
import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.model.ShabbatResultState
import il.soulSalttrader.shabbattimes.model.toUnavailabilityWarning
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.network.toBatchOutcome
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionObserver
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.BackendUnreachable
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.Connected
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.NoInternet
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.InvalidateSolarTimesUseCase
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.repository.PermissionRepository
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import il.soulSalttrader.shabbattimes.core.domain.repository.UserPreferencesRepository
import il.soulSalttrader.shabbattimes.settings.OneTimeMessage
import il.soulSalttrader.shabbattimes.settings.OneTimeMessageTracker
import il.soulSalttrader.shabbattimes.core.domain.model.ShabbatPreferences
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect.ShowToast
import il.soulSalttrader.shabbattimes.ui.event.ShabbatEvent
import il.soulSalttrader.shabbattimes.ui.event.UiEvent
import il.soulSalttrader.shabbattimes.ui.shabbat.REFRESH_GUARD
import il.soulSalttrader.shabbattimes.ui.shabbat.ShabbatUiState
import il.soulSalttrader.shabbattimes.ui.shabbat.toMessage
import il.soulSalttrader.shabbattimes.ui.shabbat.toRefreshOutcome
import il.soulSalttrader.shabbattimes.useCase.GetHalachicTimesUseCase
import il.soulSalttrader.shabbattimes.useCase.GpsRefreshRequests
import il.soulSalttrader.shabbattimes.useCase.ObserveGpsLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.RemoveSavedLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.ReorderLocationsUseCase
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel
class ShabbatViewModel @Inject constructor(
    @param:InMemory private val currentLocationRepository: CurrentLocationRepository,
    @param:Persisted private val savedLocationsRepository: SavedLocationsRepository,
    private val reorderLocationsUseCase: ReorderLocationsUseCase,
    private val getHalachicTimesUseCase: GetHalachicTimesUseCase,
    private val removeLocationUseCase: RemoveSavedLocationUseCase,
    private val invalidateSolarTimesUseCase: InvalidateSolarTimesUseCase,
    private val gpsRefreshRequests: GpsRefreshRequests,
    observeGpsLocationUseCase: ObserveGpsLocationUseCase,
    userPreferencesRepository: UserPreferencesRepository,
    permissionRepository: PermissionRepository,
    backendConnectionObserver: BackendConnectionObserver,
    oneTimeMessageTracker: OneTimeMessageTracker,
) : BaseViewModel(oneTimeMessageTracker) {

    /**
     * What one run of the load pipeline works on.
     * [refreshId] is the latest pull the run belongs to.
     * */
    private data class LoadRequest(
        val locations: List<SavedLocation>,
        val preferences: ShabbatPreferences,
        val refreshId: Long,
    )

    // Carries the id of the latest pull.
    // Other reloads (reconnect, restart) send the current id unchanged, so
    // only a run that carries a NEW id answers a pull.
    // DROP_OLDEST: the newest trigger must never be lost.
    private val reloadTrigger = MutableSharedFlow<Long>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    // Main thread only, like the rest of this ViewModel's state handling.
    private var latestRefreshId = 0L
    private var answeredRefreshId = 0L
    private var refreshGuard: Job? = null

    // null = "no status yet" (the first probe is still running).
    // The observer itself deliberately has no initial value.
    private val connectionStatus: StateFlow<BackendConnectionStatus?> =
        backendConnectionObserver.status
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    init {
        viewModelScope.launch {
            connectionStatus
                .filterNotNull()
                .pairwise() // the first status only seeds "previous": nothing to announce yet
                .collect { (previous, current) ->
                    connectionChangeMessage(previous, current)?.let { emitEffect(ShowToast(it)) }

                    // Reload on every transition INTO Connected: internet came back, or the backend did.
                    // Not a pull: the id is unchanged.
                    if (current == Connected) {
                        reloadTrigger.tryEmit(latestRefreshId)
                    }
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val halachicTimesFlow: StateFlow<List<HalachicTimes>> = combine(
        currentLocationRepository.location,
        savedLocationsRepository.locations,
        userPreferencesRepository.shabbatPreferences,
        reloadTrigger.onStart { emit(latestRefreshId) },
    ) { gpsLocation, savedLocations, preferences, refreshId ->
        val locations = buildList {
            gpsLocation?.let { add(it) }
            addAll(savedLocations)
        }

        LoadRequest(locations, preferences, refreshId)
    }.flatMapLatest { request ->
        flow {
            val results = getHalachicTimesUseCase(request.locations, request.preferences)
            val successes = results.filterIsInstance<NetworkResult.Success<HalachicTimes>>()
                .map { it.data }

            successes.toUnavailabilityWarning()?.let { message ->
                emitOnce(OneTimeMessage.UNAVAILABLE_TIME_WARNING, UiEffect.ShowSnackBar(message))
            }
            val connection = connectionStatus.value // BackendConnectionStatus?, null = not known yet
            val outcome = results.toBatchOutcome { it.userMessage(connection) }
            emitBatchOutcome(outcome)

            emit(successes)

            // No finally: flatMapLatest cancels this run when a newer one starts,
            // and a cancelled run must not end the spinner of the run that replaced it.
            val answersPull = completeRun(request.refreshId)
            // A load failure already has its message.
            // Saved times are announced only when everything loaded.
            if (answersPull && outcome is BatchOutcome.AllSucceeded) {
                successes.toRefreshOutcome().toMessage()?.let { emitEffect(ShowToast(it)) }
            }
        }.catch { cause ->
            emitEffect(ShowToast(cause.userMessage(connectionStatus.value)))
            completeRun(request.refreshId)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _state: MutableStateFlow<ShabbatUiState> = MutableStateFlow(value = ShabbatUiState())

    val state: StateFlow<ShabbatUiState> = combine(
        _state,
        halachicTimesFlow,
        observeGpsLocationUseCase(),
        savedLocationsRepository.locations,
        permissionRepository.permissionState,
    ) { state, halachicTimes, currentLocationState, savedLocations, permission ->
        ShabbatEvent.ShabbatEntryLoaded(
            savedLocations,
            currentLocationState,
            halachicTimes,
            permission,
        ).reducer reduce state
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ShabbatUiState(),
    )

    fun dispatch(event: UiEvent) {
        _state.updateAndGet { current ->
            when (event) {
                is ShabbatEvent -> event.reducer reduce current
                else -> current
            }
        }

        when (event) {
            is ShabbatEvent.LocationDeleted -> handleDeleteLocation(event)
            is ShabbatEvent.ReorderLocations -> handleReorderLocations(event)
            is ShabbatEvent.RefreshRequested -> handleRefresh()
            else -> Unit
        }
    }

    private fun handleRefresh() {
        latestRefreshId++
        startRefreshGuard()
        gpsRefreshRequests.request()
        // before the trigger: the run that follows must see everything as needing a reload
        invalidateSolarTimesUseCase()
        reloadTrigger.tryEmit(latestRefreshId)
    }

    private fun startRefreshGuard() {
        refreshGuard?.cancel()
        refreshGuard = viewModelScope.launch {
            delay(REFRESH_GUARD)
            dispatch(ShabbatEvent.RefreshFinished)
        }
    }

    /**
     * Called when a run ends.
     * Returns whether this run answers a pull that no run has answered yet.
     * An older run finishing after a newer pull must not end that pull's spinner.
     */
    private fun completeRun(refreshId: Long): Boolean {
        val answersPull = refreshId > answeredRefreshId
        if (answersPull) answeredRefreshId = refreshId

        if (refreshId >= latestRefreshId) {
            refreshGuard?.cancel()
            dispatch(ShabbatEvent.RefreshFinished)
        }
        return answersPull
    }

    private fun handleReorderLocations(event: ShabbatEvent.ReorderLocations) {
        viewModelScope.launch {
            val entries = (state.value.shabbat as? ShabbatResultState.Ready)?.entries ?: return@launch
            reorderLocationsUseCase(entries, event.from, event.to)
        }
    }

    private fun handleDeleteLocation(event: ShabbatEvent.LocationDeleted) {
        viewModelScope.launch {
            removeLocationUseCase(event.savedLocation, event.isCurrent)
        }
    }
}

/**
 * The text to announce when the connection moves from [previous] to [current], or null when there is
 * nothing to say.
 */
internal fun connectionChangeMessage(
    previous: BackendConnectionStatus,
    current: BackendConnectionStatus,
): UiText? {
    if (previous == current) return null

    return when (current) {
        NoInternet -> UiText.Resource(R.string.error_no_internet_connection)
        BackendUnreachable -> UiText.Resource(R.string.error_no_server_connection)
        Connected -> when (previous) {
            NoInternet -> UiText.Resource(R.string.restored_internet_connection)
            BackendUnreachable -> UiText.Resource(R.string.restored_server_connection)
            Connected -> null
        }
    }
}
