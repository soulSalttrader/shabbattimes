package il.soulSalttrader.shabbattimes.ui.viewModel

import app.cash.turbine.test
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ShabbatViewModelLoadFailureTest : FunSpec({

    resetMainAfterSpec()

    context("a load that fails with a network error") {
        test("should blame the internet when there is none") {
            vmTest(initialStatus = BackendConnectionStatus.NoInternet) { f ->
                f.solarTimes.failLoadsWith(networkError())

                f.vm.effects.test {
                    subscribeToHalachicTimes(f)

                    awaitItem() shouldBe failureToast(R.string.error_no_internet_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("should blame the backend when the internet is fine") {
            vmTest(initialStatus = BackendConnectionStatus.Connected) { f ->
                f.solarTimes.failLoadsWith(networkError())

                f.vm.effects.test {
                    subscribeToHalachicTimes(f)

                    awaitItem() shouldBe failureToast(R.string.error_no_server_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("should blame the backend when it is known to be unreachable") {
            vmTest(initialStatus = BackendConnectionStatus.BackendUnreachable) { f ->
                f.solarTimes.failLoadsWith(networkError())

                f.vm.effects.test {
                    subscribeToHalachicTimes(f)

                    awaitItem() shouldBe failureToast(R.string.error_no_server_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        // The first probe can still be running when the first load fails. Unknown is not "offline".
        test("should fall back to the backend message while the status is still unknown") {
            vmTest(initialStatus = null) { f ->
                f.solarTimes.failLoadsWith(networkError())

                f.vm.effects.test {
                    subscribeToHalachicTimes(f)

                    awaitItem() shouldBe failureToast(R.string.error_no_server_connection)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }
})
