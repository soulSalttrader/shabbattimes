package il.soulSalttrader.shabbattimes.ui.viewModel

import app.cash.turbine.test
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.gpsLocation
import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.ui.event.ShabbatEvent
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle

@OptIn(ExperimentalCoroutinesApi::class)
class ShabbatViewModelTest : FunSpec({

    resetMainAfterSpec()

    context("deleting a location") {
        test("should remove the GPS location as the current location") {
            vmTest { f ->
                val gps = gpsLocation()

                f.vm.dispatch(ShabbatEvent.LocationDeleted(gps, true))
                advanceUntilIdle()

                coVerify { f.removeLocation(gps, true) }
            }
        }

        test("should remove a saved location as a non-current location") {
            vmTest { f ->
                val location = jerusalemLocation()

                f.vm.dispatch(ShabbatEvent.LocationDeleted(location, false))
                advanceUntilIdle()

                coVerify { f.removeLocation(location, false) }
            }
        }
    }

    // The full transition matrix is covered by ConnectionChangeMessageTest; these tests prove the wiring.
    context("connection change toasts") {
        test("should announce lost internet") {
            vmTest(initialStatus = BackendConnectionStatus.Connected) { f ->
                f.vm.effects.test {
                    advanceUntilIdle() // the first status only seeds "previous"

                    f.connection.setStatus(BackendConnectionStatus.NoInternet)
                    advanceUntilIdle()

                    awaitItem() shouldBe toast(R.string.error_no_internet_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("should announce restored internet") {
            vmTest(initialStatus = BackendConnectionStatus.NoInternet) { f ->
                f.vm.effects.test {
                    advanceUntilIdle()

                    f.connection.setStatus(BackendConnectionStatus.Connected)
                    advanceUntilIdle()

                    awaitItem() shouldBe toast(R.string.restored_internet_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("should announce an unreachable backend") {
            vmTest(initialStatus = BackendConnectionStatus.Connected) { f ->
                f.vm.effects.test {
                    advanceUntilIdle()

                    f.connection.setStatus(BackendConnectionStatus.BackendUnreachable)
                    advanceUntilIdle()

                    awaitItem() shouldBe toast(R.string.error_no_server_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("should announce a restored backend connection") {
            vmTest(initialStatus = BackendConnectionStatus.BackendUnreachable) { f ->
                f.vm.effects.test {
                    advanceUntilIdle()

                    f.connection.setStatus(BackendConnectionStatus.Connected)
                    advanceUntilIdle()

                    awaitItem() shouldBe toast(R.string.restored_server_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("should stay silent about the first status, even when it is bad") {
            vmTest(initialStatus = BackendConnectionStatus.NoInternet) { f ->
                f.vm.effects.test {
                    advanceUntilIdle()

                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    context("reloading halachic times") {
        BackendConnectionStatus.entries.forEach { first ->
            test("should load exactly once when the first status is $first") {
                vmTest(initialStatus = first) { f ->
                    subscribeToHalachicTimes(f)

                    f.solarTimes.callCount shouldBe CALLS_PER_LOAD
                }
            }
        }

        test("should reload when internet comes back") {
            vmTest(initialStatus = BackendConnectionStatus.NoInternet) { f ->
                subscribeToHalachicTimes(f)

                f.connection.setStatus(BackendConnectionStatus.Connected)
                advanceUntilIdle()

                f.solarTimes.callCount shouldBe CALLS_PER_LOAD * 2
            }
        }

        test("should reload when the backend becomes reachable again") {
            vmTest(initialStatus = BackendConnectionStatus.BackendUnreachable) { f ->
                subscribeToHalachicTimes(f)

                f.connection.setStatus(BackendConnectionStatus.Connected)
                advanceUntilIdle()

                f.solarTimes.callCount shouldBe CALLS_PER_LOAD * 2
            }
        }

        test("should not reload when internet returns but the backend is still unreachable") {
            vmTest(initialStatus = BackendConnectionStatus.NoInternet) { f ->
                subscribeToHalachicTimes(f)

                f.connection.setStatus(BackendConnectionStatus.BackendUnreachable)
                advanceUntilIdle()

                f.solarTimes.callCount shouldBe CALLS_PER_LOAD
            }
        }

        test("should not reload when the connection gets worse") {
            vmTest(initialStatus = BackendConnectionStatus.Connected) { f ->
                subscribeToHalachicTimes(f)

                f.connection.setStatus(BackendConnectionStatus.BackendUnreachable)
                advanceUntilIdle()
                f.connection.setStatus(BackendConnectionStatus.NoInternet)
                advanceUntilIdle()

                f.solarTimes.callCount shouldBe CALLS_PER_LOAD
            }
        }
    }
})
