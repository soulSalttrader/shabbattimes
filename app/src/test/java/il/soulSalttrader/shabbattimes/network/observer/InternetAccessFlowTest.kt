package il.soulSalttrader.shabbattimes.network.observer

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import android.net.NetworkRequest
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class InternetAccessFlowTest : FunSpec({

    fun capabilities(internet: Boolean, validated: Boolean) = mockk<NetworkCapabilities> {
        every { hasCapability(NET_CAPABILITY_INTERNET) } returns internet
        every { hasCapability(NET_CAPABILITY_VALIDATED) } returns validated
    }

    // [hasDefaultNetwork] = false models "activeNetwork is null" (no default network at all),
    // as opposed to an active network that merely has no capabilities.
    class Setup(initial: NetworkCapabilities?, hasDefaultNetwork: Boolean = true) {
        val network = mockk<Network>()
        val callback = slot<ConnectivityManager.NetworkCallback>()
        val manager = mockk<ConnectivityManager> {
            val active = network.takeIf { hasDefaultNetwork }
            every { activeNetwork } returns active
            every { getNetworkCapabilities(active) } returns initial
            every { registerDefaultNetworkCallback(capture(callback)) } just Runs
            every { unregisterNetworkCallback(any<ConnectivityManager.NetworkCallback>()) } just Runs
        }
    }

    // Runs [events] against a collecting flow and returns everything it emitted.
    fun TestScope.collectWith(setup: Setup, events: Setup.() -> Unit): List<Boolean> {
        val emitted = mutableListOf<Boolean>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            setup.manager.internetAccessFlow().toList(emitted)
        }
        setup.events()
        advanceUntilIdle()
        job.cancel()
        return emitted
    }

    context("registration") {
        test("should register the default network callback and not the generic one") {
            runTest {
                val setup = Setup(capabilities(internet = true, validated = true))
                collectWith(setup) { }

                verify(exactly = 1) { setup.manager.registerDefaultNetworkCallback(any<ConnectivityManager.NetworkCallback>()) }
                verify(exactly = 0) { setup.manager.registerNetworkCallback(any<NetworkRequest>(), any<ConnectivityManager.NetworkCallback>()) }
            }
        }

        test("should unregister the callback when collection is cancelled") {
            runTest {
                val setup = Setup(capabilities(internet = true, validated = true))
                collectWith(setup) { }

                verify(exactly = 1) { setup.manager.unregisterNetworkCallback(setup.callback.captured) }
            }
        }
    }

    context("seed") {
        test("should start online when the active network is validated") {
            runTest { collectWith(Setup(capabilities(internet = true, validated = true))) { } shouldBe listOf(true) }
        }

        test("should start offline when the active network is not validated") {
            runTest { collectWith(Setup(capabilities(internet = true, validated = false))) { } shouldBe listOf(false) }
        }

        test("should start offline when the active network has no capabilities") {
            runTest { collectWith(Setup(null)) { } shouldBe listOf(false) }
        }

        // The real "no default network" case.
        // The platform callback stays silent here, so the seed is the only thing that reports offline.
        test("should start offline when there is no default network at all") {
            runTest { collectWith(Setup(initial = null, hasDefaultNetwork = false)) { } shouldBe listOf(false) }
        }
    }

    context("callbacks") {
        test("should go online once the default network becomes validated") {
            runTest {
                val emitted = collectWith(Setup(null)) {
                    callback.captured.onCapabilitiesChanged(network, capabilities(internet = true, validated = true))
                }
                emitted shouldBe listOf(false, true)
            }
        }

        test("should go offline when the default network loses validation") {
            runTest {
                val emitted = collectWith(Setup(capabilities(internet = true, validated = true))) {
                    callback.captured.onCapabilitiesChanged(network, capabilities(internet = true, validated = false))
                }
                emitted shouldBe listOf(true, false)
            }
        }

        test("should treat a network without the internet capability as offline") {
            runTest {
                val emitted = collectWith(Setup(capabilities(internet = true, validated = true))) {
                    callback.captured.onCapabilitiesChanged(network, capabilities(internet = false, validated = true))
                }
                emitted.last() shouldBe false
            }
        }

        test("should go offline when the default network is lost") {
            runTest {
                val emitted = collectWith(Setup(capabilities(internet = true, validated = true))) {
                    callback.captured.onLost(network)
                }
                emitted shouldBe listOf(true, false)
            }
        }

        test("should recover after a loss when the next default network reports itself") {
            runTest {
                val emitted = collectWith(Setup(capabilities(internet = true, validated = true))) {
                    callback.captured.onLost(network)
                    callback.captured.onCapabilitiesChanged(network, capabilities(internet = true, validated = true))
                }
                emitted shouldBe listOf(true, false, true)
            }
        }

        // A different Network object replaces the default one (e.g. Wi-Fi -> cellular).
        // Documents the validation window: the new network reports unvalidated first, then validated.
        test("should follow a replacement default network through its validation") {
            runTest {
                val emitted = collectWith(Setup(capabilities(internet = true, validated = true))) {
                    val cellular = mockk<Network>()
                    callback.captured.onCapabilitiesChanged(cellular, capabilities(internet = true, validated = false))
                    callback.captured.onCapabilitiesChanged(cellular, capabilities(internet = true, validated = true))
                }
                emitted shouldBe listOf(true, false, true)
            }
        }

        // The platform documents that synchronous getters inside callbacks are racy.
        // The mock manager is strict, so a lookup for any other network would also throw.
        test("should not query the ConnectivityManager from inside callbacks") {
            runTest {
                val setup = Setup(capabilities(internet = true, validated = true))
                collectWith(setup) {
                    callback.captured.onCapabilitiesChanged(network, capabilities(internet = true, validated = false))
                    callback.captured.onLost(network)
                }

                // Only the seed may read the manager.
                verify(exactly = 1) { setup.manager.activeNetwork }
                verify(exactly = 1) { setup.manager.getNetworkCapabilities(any<Network>()) }
            }
        }
    }

    context("backpressure") {
        // Guards `.conflate()`.
        // Without it the default 64-slot buffer fills up and trySend silently drops the NEWEST value,
        // leaving a slow collector on a stale state.
        test("should always deliver the latest state to a slow collector") {
            runTest {
                val setup = Setup(capabilities(internet = true, validated = true))
                val emitted = mutableListOf<Boolean>()
                val job = launch {
                    setup.manager.internetAccessFlow().collect {
                        delay(1_000.milliseconds)
                        emitted += it
                    }
                }
                runCurrent() // flow starts, registers its callback, seed is being processed

                val online = capabilities(internet = true, validated = true)
                repeat(200) { setup.callback.captured.onCapabilitiesChanged(setup.network, online) }
                setup.callback.captured.onLost(setup.network) // the newest state: offline

                advanceUntilIdle()
                job.cancel()

                emitted.last() shouldBe false
            }
        }
    }
})
