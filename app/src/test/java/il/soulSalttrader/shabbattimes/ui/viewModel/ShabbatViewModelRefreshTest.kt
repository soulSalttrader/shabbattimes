package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.infrastructure.refresh.SwitchableGate
import il.soulSalttrader.shabbattimes.infrastructure.refresh.subscribeToState
import il.soulSalttrader.shabbattimes.infrastructure.refresh.toasts
import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.network.observer.advanceAndRun
import il.soulSalttrader.shabbattimes.network.observer.collectValues
import il.soulSalttrader.shabbattimes.remote.backend.api.BackendApiConfig.Companion.CALL_TIMEOUT_SECONDS
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.buildSolarTimes
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.withSolarTimesCache
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.error.SelectiveFailures
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.isFor
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.asFreshLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.threeCards
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.withOtherCandleLightingOffset
import il.soulSalttrader.shabbattimes.telAvivLocation
import il.soulSalttrader.shabbattimes.ui.UiText
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import il.soulSalttrader.shabbattimes.ui.event.ShabbatEvent
import il.soulSalttrader.shabbattimes.ui.shabbat.REFRESH_GUARD
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
class ShabbatViewModelRefreshTest : FunSpec({

    resetMainAfterSpec()

    // run with data that has sunsets, so no "times unavailable" snackbar interferes
    fun Fixture.withSolarTimes() {
        solarTimes.result = NetworkResult.Success(buildSolarTimes())
    }

    context("the spinner") {
        test("should show while the reload runs") {
            val gate = SwitchableGate()
            vmTest(decorate = { gate.decorate(it).asFreshLookup() }) { f ->
                subscribeToState(f)
                gate.close()

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                runCurrent() // not advanceUntilIdle: that would also run the guard's timer

                f.vm.state.value.isRefreshing shouldBe true
            }
        }

        test("should hide when the reload completes") {
            val gate = SwitchableGate()
            vmTest(decorate = { gate.decorate(it).asFreshLookup() }) { f ->
                subscribeToState(f)
                gate.close()
                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                runCurrent()

                gate.open()
                advanceUntilIdle()

                f.vm.state.value.isRefreshing shouldBe false
            }
        }

        test("should hide when every load fails") {
            vmTest { f ->
                subscribeToState(f)
                f.solarTimes.result = NetworkResult.Failure(IllegalStateException("offline"))

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                f.vm.state.value.isRefreshing shouldBe false
            }
        }

        test("should hide when the load throws") {
            vmTest { f ->
                subscribeToState(f)
                f.throwOnLoadsWith(IllegalStateException("bug"))

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                f.vm.state.value.isRefreshing shouldBe false
            }
        }

        test("should end with a single hidden spinner when refreshed twice") {
            val gate = SwitchableGate()
            vmTest(decorate = { gate.decorate(it).asFreshLookup() }) { f ->
                val spinner = collectValues(f.vm.state.map { it.isRefreshing }.distinctUntilChanged())
                advanceUntilIdle()
                gate.close()

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                runCurrent()
                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                runCurrent()
                gate.open()
                advanceUntilIdle()

                spinner.values shouldBe listOf(false, true, false)
            }
        }

        test("should hide at the guard time when no load ever finishes") {
            val gate = SwitchableGate()
            vmTest(decorate = { gate.decorate(it).asFreshLookup() }) { f ->
                subscribeToState(f)
                gate.close() // never opened again
                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                runCurrent()

                advanceAndRun(REFRESH_GUARD - 1.milliseconds)
                f.vm.state.value.isRefreshing shouldBe true

                advanceAndRun(1.milliseconds)
                f.vm.state.value.isRefreshing shouldBe false
            }
        }
    }

    context("reloading") {
        test("should invalidate the cache once per refresh") {
            vmTest { f ->
                subscribeToHalachicTimes(f)

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                f.cacheControl.invalidations shouldBe 1
            }
        }

        test("should request every card again even though it is cached") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                f.withSolarTimes()
                val cards = threeCards()
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe cards.size * CALLS_PER_LOAD
            }
        }

        test("should serve a later offset change from the cache again") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                f.withSolarTimes()
                f.savedLocations.value = threeCards()
                subscribeToHalachicTimes(f)
                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()
                val before = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherCandleLightingOffset()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe 0
            }
        }
    }

    context("telling the user") {
        test("should say saved times are shown when every card fell back") {
            val failures = SelectiveFailures()
            vmTest(decorate = { withSolarTimesCache(failures.decorate(it)) }) { f ->
                f.withSolarTimes()
                f.savedLocations.value = listOf(jerusalemLocation(), telAvivLocation())
                val effects = collectEffects(f)
                subscribeToHalachicTimes(f)
                effects.clear()
                failures.failWhen = { true }

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                effects.toasts() shouldBe listOf(toast(R.string.refresh_failed_showing_saved))
            }
        }

        test("should say how many cards fell back when only some did") {
            val failures = SelectiveFailures()
            val jerusalem = jerusalemLocation()
            vmTest(decorate = { withSolarTimesCache(failures.decorate(it)) }) { f ->
                f.withSolarTimes()
                f.savedLocations.value = listOf(jerusalem, telAvivLocation())
                val effects = collectEffects(f)
                subscribeToHalachicTimes(f)
                effects.clear()
                failures.failWhen = { it.isFor(jerusalem) }

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                effects.toasts() shouldBe listOf(
                    UiEffect.ShowToast(UiText.Resource(R.string.refresh_failed_partial, listOf(1, 2))),
                )
            }
        }

        test("should stay silent when every card refreshed") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                f.withSolarTimes()
                val effects = collectEffects(f)
                subscribeToHalachicTimes(f)
                effects.clear()

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                effects.toasts().shouldBeEmpty()
            }
        }

        test("should report only the load failure when no card could load") {
            val failures = SelectiveFailures().apply { failWhen = { true } }
            vmTest(decorate = { withSolarTimesCache(failures.decorate(it)) }) { f ->
                val effects = collectEffects(f)
                subscribeToHalachicTimes(f)
                effects.clear()

                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()

                effects.toasts() shouldHaveSize 1
                effects.toasts() shouldNotContain toast(R.string.refresh_failed_showing_saved)
            }
        }

        test("should not announce saved times again after a change that is not a pull") {
            val failures = SelectiveFailures()
            vmTest(decorate = { withSolarTimesCache(failures.decorate(it)) }) { f ->
                f.withSolarTimes()
                val effects = collectEffects(f)
                subscribeToHalachicTimes(f)
                failures.failWhen = { true }
                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()
                effects.clear()

                f.preferences.value = f.preferences.value.withOtherCandleLightingOffset()
                advanceUntilIdle()

                effects.toasts().shouldBeEmpty()
            }
        }

        test("should not announce saved times after a reconnect") {
            val failures = SelectiveFailures()
            vmTest(
                initialStatus = BackendConnectionStatus.NoInternet,
                decorate = { withSolarTimesCache(failures.decorate(it)) },
            ) { f ->
                f.withSolarTimes()
                val effects = collectEffects(f)
                subscribeToHalachicTimes(f)
                failures.failWhen = { true }
                f.vm.dispatch(ShabbatEvent.RefreshRequested)
                advanceUntilIdle()
                effects.clear()

                f.connection.setStatus(BackendConnectionStatus.Connected)
                advanceUntilIdle()

                effects.toasts() shouldNotContain toast(R.string.refresh_failed_showing_saved)
            }
        }
    }

    context("refresh guard duration") {
        test("should exceed the backend call timeout") {
            REFRESH_GUARD shouldBeGreaterThan CALL_TIMEOUT_SECONDS.seconds
        }

        test("should request a fresh GPS lookup on pull-to-refresh") {
            val fixture = Fixture(initialStatus = null)
            fixture.vm.dispatch(ShabbatEvent.RefreshRequested)

            fixture.refresh.generation.value shouldBe 1
        }
    }
})
