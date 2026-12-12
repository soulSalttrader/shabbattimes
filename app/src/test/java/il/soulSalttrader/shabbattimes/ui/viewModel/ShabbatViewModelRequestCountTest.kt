package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.gpsLocation
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.RequestGate
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.threeCards
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.withOtherCandleLightingOffset
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.withOtherHavdalahOffset
import il.soulSalttrader.shabbattimes.ui.event.ShabbatEvent
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle

@OptIn(ExperimentalCoroutinesApi::class)
class ShabbatViewModelRequestCountTest : FunSpec({

    resetMainAfterSpec()

    context("cold start") {
        test("should request both days of every card once") {
            vmTest { f ->
                val cards = threeCards()
                f.savedLocations.value = cards

                subscribeToHalachicTimes(f)

                f.solarTimes.callCount shouldBe cards.size * CALLS_PER_LOAD
            }
        }
    }

    context("deleting a card") {
        test("should request both days of every remaining card again") {
            vmTest { f ->
                val cards = threeCards()
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.vm.dispatch(ShabbatEvent.LocationDeleted(cards.last(), isCurrent = false))
                f.savedLocations.value = cards.dropLast(1)
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe (cards.size - 1) * CALLS_PER_LOAD
            }
        }
    }

    context("changing an offset") {
        test("should request every card again when only the candle lighting offset changes") {
            vmTest { f ->
                val cards = threeCards()
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherCandleLightingOffset()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe cards.size * CALLS_PER_LOAD
            }
        }

        test("should request every card again when only the havdalah offset changes") {
            vmTest { f ->
                val cards = threeCards()
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherHavdalahOffset()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe cards.size * CALLS_PER_LOAD
            }
        }

        test("should request every card again for each of two successive offset changes") {
            vmTest { f ->
                val cards = threeCards()
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherCandleLightingOffset()
                advanceUntilIdle()
                f.preferences.value = f.preferences.value.withOtherHavdalahOffset()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe 2 * cards.size * CALLS_PER_LOAD
            }
        }
    }

    context("GPS location arriving while the first load is in flight") {
        test("should start the saved card's requests a second time") {
            // TODO(#SOL_32): Replace this characterization assertion
            // when saved-card requests are made single-flight.
            // Currently documents 2 + 4 requests:
            // the cancelled initial run + GPS and saved-card requests.

            val gate = RequestGate()
            vmTest(decorate = gate::decorate) { f ->
                subscribeToHalachicTimes(f) // first run: the saved card's requests wait at the gate

                f.currentLocation.value = gpsLocation() // flatMapLatest cancels the first run
                advanceUntilIdle()
                gate.release()
                advanceUntilIdle()

                // Single-flight would make this 2 * CALLS_PER_LOAD.
                gate.started shouldBe (1 + 2) * CALLS_PER_LOAD
            }
        }
    }
})
