package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.lifecycle.FakeAppForegroundObserver
import il.soulSalttrader.shabbattimes.network.observer.DebouncedInternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.FakeInternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.FakeInternetAccessSource
import il.soulSalttrader.shabbattimes.network.observer.advanceAndRun
import il.soulSalttrader.shabbattimes.network.observer.collectValues
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendPollingConnectionObserver.Companion.HEALTHY_POLL_INTERVAL
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class BackendPollingConnectionObserverSharingTest : FunSpec({
    context("replay") {
        test("should give the latest status to a collector that arrives while sharing is active") {
            sharingTest { f ->
                collectValues(f.observer.status)
                runCurrent()

                val late = collectValues(f.observer.status)
                runCurrent()

                late.values shouldContainExactly listOf(BackendConnectionStatus.Connected)
            }
        }

        test("should not replay a stale status after sharing stopped") {
            sharingTest { f ->
                val first = collectValues(f.observer.status)
                runCurrent()
                first.values shouldContainExactly listOf(BackendConnectionStatus.Connected)

                first.cancel()
                advanceAndRun(STOP_TIMEOUT)
                f.backend.reachable = false

                val late = collectValues(f.observer.status)
                runCurrent()

                late.values shouldContainExactly listOf(BackendConnectionStatus.BackendUnreachable)
            }
        }
    }

    context("polling lifetime") {
        test("should stop probing the backend once nobody collects") {
            sharingTest { f ->
                val collector = collectValues(f.observer.status)
                runCurrent()

                collector.cancel()
                advanceAndRun(2.minutes)

                f.backend.calls shouldBe 1
            }
        }

        test("should not restart probing when a collector returns within the grace period") {
            sharingTest { f ->
                val first = collectValues(f.observer.status)
                runCurrent()

                first.cancel()
                advanceAndRun(STOP_TIMEOUT / 2)
                collectValues(f.observer.status)
                advanceAndRun(STOP_TIMEOUT / 2)

                f.backend.calls shouldBe 1
            }
        }

        test("should serve several collectors from a single polling loop") {
            sharingTest { f ->
                collectValues(f.observer.status)
                collectValues(f.observer.status)
                runCurrent()

                advanceAndRun(HEALTHY_POLL_INTERVAL - 1.milliseconds)

                f.backend.calls shouldBe 1 // two loops would have probed twice
            }
        }
    }

    context("together with the real internet access observer") {
        // The device goes offline while nobody is watching.
        // If DebouncedInternetAccessObserver replayed its stale `true`, the polling observer would start probing at once,
        // the probe would fail fast and BackendUnreachable would be reported for a moment (and toasted) before the fresh `false` arrives.
        test("should report NoInternet, never BackendUnreachable, when the device went offline while nobody was watching") {
            runTest {
                val source = FakeInternetAccessSource()
                val backend = FakeBackendReachabilityChecker()
                val probeRequests = BackendProbeRequests()
                val appForeground = FakeAppForegroundObserver()
                val observer = BackendPollingConnectionObserver(
                    networkObserver = DebouncedInternetAccessObserver(source, backgroundScope),
                    backendReachability = backend,
                    scope = backgroundScope,
                    probeRequests = probeRequests,
                    appForeground = appForeground,
                )

                source.emit(true)
                val first = collectValues(observer.status)
                advanceAndRun(DEBOUNCE)
                first.values shouldContainExactly listOf(BackendConnectionStatus.Connected)

                first.cancel()
                advanceAndRun(1.minutes) // both layers stop sharing and drop what they replay

                source.emit(false)
                backend.reachable = false // offline: the backend cannot be reached either
                val second = collectValues(observer.status)
                advanceAndRun(DEBOUNCE)

                second.values shouldContainExactly listOf(BackendConnectionStatus.NoInternet)
            }
        }
    }
})

private val DEBOUNCE = DebouncedInternetAccessObserver.DEBOUNCE_MS.milliseconds
private val STOP_TIMEOUT = BackendPollingConnectionObserver.STOP_TIMEOUT_MS.milliseconds

private class Fixture(scope: CoroutineScope) {
    val internet = FakeInternetAccessObserver(initialConnected = true)
    val backend = FakeBackendReachabilityChecker()
    val probeRequests = BackendProbeRequests()
    val appForeground = FakeAppForegroundObserver()
    val observer = BackendPollingConnectionObserver(
        networkObserver = internet,
        backendReachability = backend,
        scope = scope,
        probeRequests = probeRequests,
        appForeground = appForeground,
    )
}

private fun sharingTest(block: suspend TestScope.(Fixture) -> Unit) = runTest {
    this.block(Fixture(backgroundScope))
}
