package il.soulSalttrader.shabbattimes.ui.viewModel

import androidx.annotation.StringRes
import il.soulSalttrader.shabbattimes.core.domain.calendar.ShabbatCalendar
import il.soulSalttrader.shabbattimes.core.domain.calendar.stubWeekendDates
import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.model.LocationPermission
import il.soulSalttrader.shabbattimes.core.domain.model.SavedLocation
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.RecordingCacheControl
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.InvalidateSolarTimesUseCase
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesCacheControl
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.asFreshLookup
import il.soulSalttrader.shabbattimes.core.domain.repository.CurrentLocationRepository
import il.soulSalttrader.shabbattimes.repository.PermissionRepository
import il.soulSalttrader.shabbattimes.core.domain.repository.SavedLocationsRepository
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
import il.soulSalttrader.shabbattimes.core.domain.repository.UserPreferencesRepository
import il.soulSalttrader.shabbattimes.settings.solarPosition.SolarDepressionTimeCalculator
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.useCase.GetHalachicTimesUseCase
import il.soulSalttrader.shabbattimes.useCase.GpsRefreshRequests
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import il.soulSalttrader.shabbattimes.useCase.ObserveGpsLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.RemoveSavedLocationUseCase
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle

internal const val CALLS_PER_LOAD = 2 // one repository call per day: Friday and Saturday
internal val TEST_ZONE_ID = ZoneId.of("Asia/Jerusalem")

internal fun toast(@StringRes message: Int) = UiEffect.ShowToast(UiText.Resource(message))

/** Subscribes to the halachic times like the UI would and lets the initial load finish. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.subscribeToHalachicTimes(f: Fixture) {
    backgroundScope.launch { f.vm.halachicTimesFlow.collect() }
    advanceUntilIdle()
}

/** Collects the ViewModel's effects from now on. Call BEFORE [subscribeToHalachicTimes] so no effect is missed. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.collectEffects(f: Fixture): MutableList<UiEffect> {
    val effects = mutableListOf<UiEffect>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
        f.vm.effects.collect { effects += it }
    }
    return effects
}

/** Makes the use case throw before it reaches the repository, so the exception escapes into the ViewModel's flow. */
internal fun Fixture.throwOnLoadsWith(error: Throwable) {
    coEvery { shabbatCalendar.dates(TEST_ZONE_ID) } throws error // coEvery works for suspend and non-suspend
}

/** Back to the relaxed default. */
internal fun Fixture.stopThrowing() {
    clearMocks(shabbatCalendar)
    shabbatCalendar.stubWeekendDates(TEST_ZONE_ID)
}

/** Guard against vacuous tests: if the repository was called, the failure became a NetworkResult.Failure instead. */
internal fun Fixture.shouldHaveEscapedUseCase(callsBefore: Int) =
    withClue("the exception must escape before the repository is reached; otherwise it was mapped to a Failure") {
        solarTimes.callCount shouldBe callsBefore
    }

internal class Fixture(
    initialStatus: BackendConnectionStatus?,
    decorate: (SolarTimesRepository) -> SolarTimesLookup = { it.asFreshLookup() },
) {
    val connection = FakeBackendConnectionObserver(initialStatus)
    val solarTimes = FakeSolarTimesRepository()
    val removeLocation = mockk<RemoveSavedLocationUseCase>(relaxed = true)

    val savedLocations = MutableStateFlow(listOf(jerusalemLocation()))
    val currentLocation = MutableStateFlow<SavedLocation?>(null)
    val preferences = MutableStateFlow(HalachicTimesFixtures.preferences())
    val shabbatCalendar = mockk<ShabbatCalendar>(relaxed = true).apply { stubWeekendDates(TEST_ZONE_ID) }
    val refresh = GpsRefreshRequests()

    val cacheControl: RecordingCacheControl
    val vm: ShabbatViewModel

    init {
        val currentLocationRepository = mockk<CurrentLocationRepository>(relaxed = true)
        val savedLocationsRepository = mockk<SavedLocationsRepository>(relaxed = true)
        val userPreferencesRepository = mockk<UserPreferencesRepository>(relaxed = true)
        val permissionRepository = mockk<PermissionRepository>(relaxed = true)
        val observeGpsLocation = mockk<ObserveGpsLocationUseCase>(relaxed = true)

        every { currentLocationRepository.location } returns currentLocation
        every { savedLocationsRepository.locations } returns savedLocations
        every { userPreferencesRepository.shabbatPreferences } returns preferences
        every { permissionRepository.permissionState } returns MutableStateFlow(mockk<LocationPermission>(relaxed = true))
        every { observeGpsLocation() } returns MutableStateFlow(CurrentLocationState.Idle)

        val lookup = decorate(solarTimes)
        // the real cache is its own control, with a plain lookup the calls are only recorded
        cacheControl = RecordingCacheControl(forwardTo = lookup as? SolarTimesCacheControl)

        vm = ShabbatViewModel(
            currentLocationRepository = currentLocationRepository,
            savedLocationsRepository = savedLocationsRepository,
            reorderLocationsUseCase = mockk(relaxed = true),
            getHalachicTimesUseCase = GetHalachicTimesUseCase(
                lookup,
                shabbatCalendar,
                mockk<SolarDepressionTimeCalculator>(relaxed = true),
            ),
            removeLocationUseCase = removeLocation,
            invalidateSolarTimesUseCase = InvalidateSolarTimesUseCase(cacheControl),
            observeGpsLocationUseCase = observeGpsLocation,
            userPreferencesRepository = userPreferencesRepository,
            permissionRepository = permissionRepository,
            backendConnectionObserver = connection,
            oneTimeMessageTracker = mockk(relaxed = true),
            gpsRefreshRequests = refresh,
        )
    }
}
