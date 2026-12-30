package il.soulSalttrader.shabbattimes.ui.event

import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.model.LocationPermission
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.model.ShabbatEntry
import il.soulSalttrader.shabbattimes.model.ShabbatResultState
import il.soulSalttrader.shabbattimes.model.findForLocation
import il.soulSalttrader.shabbattimes.model.resolveLocationStatus
import il.soulSalttrader.shabbattimes.model.toDisplay
import il.soulSalttrader.shabbattimes.ui.reducer.Reducible
import il.soulSalttrader.shabbattimes.ui.reducer.ShabbatReducer
import il.soulSalttrader.shabbattimes.ui.shabbat.ShabbatUiState
import kotlinx.collections.immutable.toImmutableList

sealed interface ShabbatEvent : UiEvent, Reducible<ShabbatUiState> {
    data class ShabbatEntryLoaded(
        val savedLocations: List<SavedLocation>,
        val currentLocation: CurrentLocationState,
        val halachicTimes: List<HalachicTimes>,
        val permission: LocationPermission,
    ) : ShabbatEvent {
        override val reducer = ShabbatReducer { state ->
            val shabbatEntries = savedLocations.map { location ->
                ShabbatEntry(
                    location = location,
                    times = halachicTimes.findForLocation(location)?.toDisplay(),
                    status = resolveLocationStatus(
                        location = location,
                        currentLocation = currentLocation,
                        permission = permission,
                    ),
                )
            }.toImmutableList()

            state.copy(
                shabbat = when {
                    savedLocations.isEmpty() -> ShabbatResultState.Empty
                    else -> ShabbatResultState.Ready(shabbatEntries)
                },
            )
        }
    }

    data class LocationDeleted(val savedLocation: SavedLocation, val isCurrent: Boolean) : ShabbatEvent {
        // The reducer is a no-op because the repository flow handles the UI update reactively
        override val reducer = ShabbatReducer { state -> state }
    }

    data class ReorderLocations(val from: Int, val to: Int) : ShabbatEvent {
        // The reducer is a no-op because order is persisted to the repository,
        // which triggers ShabbatEntryLoaded to rebuild entries in the correct order reactively
        override val reducer = ShabbatReducer { state -> state }
    }

    data object RefreshRequested : ShabbatEvent {
        // the side effect (invalidate and reload) lives in the ViewModel
        override val reducer = ShabbatReducer { state -> state.copy(isRefreshing = true) }
    }

    data object RefreshFinished : ShabbatEvent {
        override val reducer = ShabbatReducer { state -> state.copy(isRefreshing = false) }
    }
}
