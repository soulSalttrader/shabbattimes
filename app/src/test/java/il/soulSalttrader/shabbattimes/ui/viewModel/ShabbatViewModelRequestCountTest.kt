package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.gpsLocation
import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.RequestGate
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.buildSolarTimes
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache.withSolarTimesCache
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.error.SelectiveFailures
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.isFor
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.threeCards
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.withOtherCandleLightingOffset
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.withOtherHavdalahOffset
import il.soulSalttrader.shabbattimes.telAvivLocation
import il.soulSalttrader.shabbattimes.ui.event.ShabbatEvent
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import io.kotest.core.spec.style.FunSpec
import io.kotest.inspectors.forAll
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle

@OptIn(ExperimentalCoroutinesApi::class)
class ShabbatViewModelRequestCountTest : FunSpec({

    resetMainAfterSpec()

    context("cold start") {
        test("should request both days of every card once") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                val cards = threeCards()
                f.savedLocations.value = cards

                subscribeToHalachicTimes(f)

                f.solarTimes.callCount shouldBe cards.size * CALLS_PER_LOAD
            }
        }
    }

    context("deleting a card") {
        test("should not request anything again") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                val cards = threeCards()
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.vm.dispatch(ShabbatEvent.LocationDeleted(cards.last(), isCurrent = false))
                f.savedLocations.value = cards.dropLast(1)
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe 0
            }
        }
    }

    context("reordering cards") {
        test("should not request anything again") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                val cards = threeCards()
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.savedLocations.value = cards.reversed()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe 0
            }
        }
    }

    context("adding a card") {
        test("should request only the new card's days") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                val cards = listOf(jerusalemLocation(), telAvivLocation())
                f.savedLocations.value = cards
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.savedLocations.value = cards + HalachicTimesFixtures.brno().location
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe CALLS_PER_LOAD
            }
        }
    }

    context("changing an offset") {
        test("should not request anything again when only the candle lighting offset changes") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                f.savedLocations.value = threeCards()
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherCandleLightingOffset()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe 0
            }
        }

        test("should not request anything again when only the havdalah offset changes") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                f.savedLocations.value = threeCards()
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherHavdalahOffset()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe 0
            }
        }

        test("should not request anything again for two successive offset changes") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                f.savedLocations.value = threeCards()
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherCandleLightingOffset()
                advanceUntilIdle()
                f.preferences.value = f.preferences.value.withOtherHavdalahOffset()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe 0
            }
        }

        test("should apply the new candle lighting offset to the cached solar times") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                f.solarTimes.result = NetworkResult.Success(buildSolarTimes())
                subscribeToHalachicTimes(f)
                val before = f.vm.halachicTimesFlow.value.single()
                val callsBefore = f.solarTimes.callCount

                f.preferences.value = f.preferences.value.withOtherCandleLightingOffset()
                advanceUntilIdle()

                val after = f.vm.halachicTimesFlow.value.single()
                after.candleLighting shouldNotBe before.candleLighting
                f.solarTimes.callCount shouldBe callsBefore
            }
        }
    }

    context("reloading after a failure") {
        test("should refetch only the cards whose request failed when the connection returns") {
            val failures = SelectiveFailures()
            val jerusalem = jerusalemLocation()
            failures.failWhen = { it.isFor(jerusalem) }

            vmTest(
                initialStatus = BackendConnectionStatus.NoInternet,
                decorate = { withSolarTimesCache(failures.decorate(it)) },
            ) { f ->
                f.savedLocations.value = listOf(jerusalem, telAvivLocation())
                subscribeToHalachicTimes(f)
                failures.queries shouldHaveSize 2 * CALLS_PER_LOAD
                failures.queries.clear()
                failures.failWhen = { false }

                f.connection.setStatus(BackendConnectionStatus.Connected)
                advanceUntilIdle()

                failures.queries shouldHaveSize CALLS_PER_LOAD
                failures.queries.forAll { it.isFor(jerusalem) shouldBe true }
            }
        }
    }

    context("GPS location arriving") {
        test("should request only the GPS card when the first load has already finished") {
            vmTest(decorate = ::withSolarTimesCache) { f ->
                subscribeToHalachicTimes(f)
                val before = f.solarTimes.callCount

                f.currentLocation.value = gpsLocation()
                advanceUntilIdle()

                f.solarTimes.callCount - before shouldBe CALLS_PER_LOAD
            }
        }

        test("should start the saved card's requests a second time while the first load is in flight") {
            // #SOL_32 FIXED
            // when saved-card requests are made single-flight.
            // Currently documents 2 + 4 requests:
            // the cancelled initial run + GPS and saved-card requests.

            val gate = RequestGate()
            vmTest(decorate = { withSolarTimesCache(gate.decorate(it)) }) { f ->
                subscribeToHalachicTimes(f) // first run: the saved card's requests wait at the gate

                f.currentLocation.value = gpsLocation() // flatMapLatest cancels the first run
                advanceUntilIdle()
                gate.release()
                advanceUntilIdle()

                // A cancelled load stores nothing, so the cache cannot help: 2 (cancelled run) + 4 (GPS + saved card).
                // Commit 7 (single-flight) flips this to 2 * CALLS_PER_LOAD.
                // gate.started shouldBe (1 + 2) * CALLS_PER_LOAD
                gate.started shouldBe 2 * CALLS_PER_LOAD
            }
        }

        test("should request each card's days only once while the first load is in flight") {
            val gate = RequestGate()
            vmTest(decorate = { withSolarTimesCache(gate.decorate(it)) }) { f ->
                subscribeToHalachicTimes(f)

                f.currentLocation.value = gpsLocation()
                advanceUntilIdle()
                gate.release()
                advanceUntilIdle()

                gate.started shouldBe 2 * CALLS_PER_LOAD
                f.vm.halachicTimesFlow.value shouldHaveSize 2
            }
        }
    }
})
