package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.ui.event.GpsEvent
import il.soulSalttrader.shabbattimes.ui.gps.GpsResultState
import il.soulSalttrader.shabbattimes.useCase.ClearGpsLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.GpsRefreshRequests
import il.soulSalttrader.shabbattimes.useCase.PRAGUE
import il.soulSalttrader.shabbattimes.useCase.ResolveGpsLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.UpdateCurrentLocationUseCase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GpsViewModelTest : FunSpec({
    lateinit var update: UpdateCurrentLocationUseCase
    lateinit var clear: ClearGpsLocationUseCase
    lateinit var results: MutableSharedFlow<GpsResultState>
    lateinit var refresh: GpsRefreshRequests

    beforeTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        update = mockk(relaxed = true)
        clear = mockk(relaxed = true)
        results = MutableSharedFlow()
        refresh = GpsRefreshRequests()
    }

    afterTest { Dispatchers.resetMain() }

    fun TestScope.startViewModel(): List<UiEffect> {
        val resolve = mockk<ResolveGpsLocationUseCase>()
        every { resolve() } returns results
        val viewModel = GpsViewModel(
            updateCurrentLocationUseCase = update,
            clearGpsLocationUseCase = clear,
            gpsLocationRepository = mockk(relaxed = true),
            gpsRefreshRequests = refresh,
            resolveGpsLocationUseCase = resolve,
            oneTimeMessageTracker = mockk(relaxed = true),
        )
        val effects = mutableListOf<UiEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects += it }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        return effects
    }

    fun createViewModel(): GpsViewModel {
        val resolve = mockk<ResolveGpsLocationUseCase>()
        every { resolve() } returns results

        return GpsViewModel(
            updateCurrentLocationUseCase = update,
            clearGpsLocationUseCase = clear,
            gpsLocationRepository = mockk(relaxed = true),
            gpsRefreshRequests = refresh,
            resolveGpsLocationUseCase = resolve,
            oneTimeMessageTracker = mockk(relaxed = true),
        )
    }

    context("NoPlace") {
        test("should clear the GPS location and show a message") {
            runTest {
                val effects = startViewModel()

                results.emit(GpsResultState.NoPlace)

                coVerify(exactly = 1) { clear() }
                effects shouldHaveSize 1
            }
        }

        test("should show the message once for consecutive NoPlace results") {
            runTest {
                val effects = startViewModel()

                results.emit(GpsResultState.NoPlace)
                results.emit(GpsResultState.Loading)
                results.emit(GpsResultState.NoPlace)

                effects shouldHaveSize 1
            }
        }

        test("should show the message again after a place was resolved") {
            runTest {
                val effects = startViewModel()

                results.emit(GpsResultState.NoPlace)
                results.emit(GpsResultState.Resolved(PRAGUE))
                results.emit(GpsResultState.NoPlace)

                effects shouldHaveSize 2
                coVerify(exactly = 1) { update(PRAGUE) }
            }
        }
    }

    context("other states") {
        test("should not clear the last known location") {
            runTest {
                val effects = startViewModel()

                results.emit(GpsResultState.Idle)
                results.emit(GpsResultState.Loading)
                results.emit(GpsResultState.Failure(IOException()))

                coVerify(exactly = 0) { clear() }
                effects shouldHaveSize 0
            }
        }

        test("should request a fresh lookup on a manual request") {
            runTest {
                val viewModel = createViewModel()

                viewModel.dispatch(GpsEvent.GpsLocationRequested)

                refresh.generation.value shouldBe 1
            }
        }
    }
})
