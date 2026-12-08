package il.soulSalttrader.shabbattimes.ui.viewModel

import androidx.annotation.StringRes
import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.model.ShabbatCalendar
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.repository.SavedLocationsRepository
import il.soulSalttrader.shabbattimes.repository.UserPreferencesRepository
import il.soulSalttrader.shabbattimes.settings.ShabbatPreferences
import il.soulSalttrader.shabbattimes.settings.solarPosition.SolarDepressionTimeCalculator
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.useCase.GetHalachicTimesUseCase
import il.soulSalttrader.shabbattimes.useCase.RemoveSavedLocationUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

internal const val CALLS_PER_LOAD = 2 // one repository call per day: Friday and Saturday

internal fun toast(@StringRes message: Int) = UiEffect.ShowToast(UiText.Resource(message))

/** Subscribes to the halachic times like the UI would and lets the initial load finish. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.subscribeToHalachicTimes(f: Fixture) {
    backgroundScope.launch { f.vm.halachicTimesFlow.collect() }
    advanceUntilIdle()
}

internal class Fixture(initialStatus: BackendConnectionStatus?) {
    val connection = FakeBackendConnectionObserver(initialStatus)
    val solarTimes = FakeSolarTimesRepository()
    val removeLocation = mockk<RemoveSavedLocationUseCase>(relaxed = true)

    val vm: ShabbatViewModel

    init {
        val shabbatPreferences = mockk<ShabbatPreferences>(relaxed = true)
        val currentLocationRepository = mockk<CurrentLocationRepository>(relaxed = true)
        val savedLocationsRepository = mockk<SavedLocationsRepository>(relaxed = true)
        val userPreferencesRepository = mockk<UserPreferencesRepository>(relaxed = true)

        every { currentLocationRepository.location } returns MutableStateFlow(null)
        every { savedLocationsRepository.locations } returns MutableStateFlow(listOf(jerusalemLocation()))
        every { userPreferencesRepository.shabbatPreferences } returns MutableStateFlow(shabbatPreferences)

        vm = ShabbatViewModel(
            currentLocationRepository = currentLocationRepository,
            savedLocationsRepository = savedLocationsRepository,
            reorderLocationsUseCase = mockk(relaxed = true),
            getHalachicTimesUseCase = GetHalachicTimesUseCase(
                solarTimes,
                mockk<ShabbatCalendar>(relaxed = true),
                mockk<SolarDepressionTimeCalculator>(relaxed = true),
            ),
            removeLocationUseCase = removeLocation,
            observeGpsLocationUseCase = mockk(relaxed = true),
            userPreferencesRepository = userPreferencesRepository,
            permissionRepository = mockk(relaxed = true),
            backendConnectionObserver = connection,
            oneTimeMessageTracker = mockk(relaxed = true),
        )
    }
}
