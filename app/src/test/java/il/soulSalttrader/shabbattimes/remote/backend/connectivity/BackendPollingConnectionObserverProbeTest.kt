package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.lifecycle.FakeAppForegroundObserver
import il.soulSalttrader.shabbattimes.network.observer.FakeInternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.advanceAndRun
import il.soulSalttrader.shabbattimes.network.observer.collectValues
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.BackendUnreachable
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.Connected
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.NoInternet
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendPollingConnectionObserver.Companion.HEALTHY_POLL_INTERVAL
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendPollingConnectionObserver.Companion.MIN_PROBE_GAP
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackendPollingConnectionObserverProbeTest : FunSpec({
    context("a failed request is reported") {
        test("should flip the status within the minimum gap instead of waiting for the next poll") {
            probeTest { f ->
                val status = collectValues(f.observer.status)
                runCurrent()
                f.backend.reachable = false

                f.probeRequests.requestProbe()

                advanceAndRun(MIN_PROBE_GAP - 1.milliseconds)
                status.values shouldContainExactly listOf(Connected)
                advanceAndRun(1.milliseconds)
                status.values shouldContainExactly listOf(Connected, BackendUnreachable)
            }
        }

        test("should probe at once when the report comes after the minimum gap has passed") {
            probeTest { f ->
                val status = collectValues(f.observer.status)
                runCurrent()
                advanceAndRun(MIN_PROBE_GAP)
                f.backend.reachable = false

                f.probeRequests.requestProbe()
                runCurrent() // no virtual time passes

                status.values shouldContainExactly listOf(Connected, BackendUnreachable)
                f.backend.calls shouldBe 2
            }
        }

        test("should turn a burst of reports into a single probe") {
            probeTest { f ->
                collectValues(f.observer.status)
                runCurrent()

                repeat(10) { f.probeRequests.requestProbe() }
                advanceAndRun(MIN_PROBE_GAP)
                advanceAndRun(10.seconds)

                f.backend.calls shouldBe 2 // the initial probe and one for the whole burst
            }
        }

        test("should never probe more often than the minimum gap, however many reports arrive") {
            probeTest { f ->
                collectValues(f.observer.status)
                runCurrent()

                repeat(100) {
                    f.probeRequests.requestProbe()
                    advanceAndRun(100.milliseconds) // 10 seconds in total
                }

                f.backend.calls shouldBeLessThanOrEqual 1 + (10.seconds / MIN_PROBE_GAP).toInt()
            }
        }
    }

    context("a report that is not news") {
        // Without discardPending() the stale report would cause a second, pointless probe shortly after.
        test("should ignore a report made while there was no internet") {
            probeTest { f ->
                f.internet.setConnected(false)
                val status = collectValues(f.observer.status)
                runCurrent()
                status.values shouldContainExactly listOf(NoInternet)

                f.probeRequests.requestProbe() // nobody is polling: this is not a probe request for anyone
                f.internet.setConnected(true)
                runCurrent()
                advanceAndRun(10.seconds)

                f.backend.calls shouldBe 1
            }
        }
    }

    context("without reports") {
        test("should keep the normal poll cadence") {
            probeTest { f ->
                collectValues(f.observer.status)
                runCurrent()

                advanceAndRun(HEALTHY_POLL_INTERVAL - 1.milliseconds)
                f.backend.calls shouldBe 1

                advanceAndRun(1.milliseconds)
                f.backend.calls shouldBe 2
            }
        }
    }
})

private class ObserverProbeFixture(scope: CoroutineScope) {
    val internet = FakeInternetAccessObserver(initialConnected = true)
    val backend = FakeBackendReachabilityChecker()
    val probeRequests = BackendProbeRequests()
    val appForeground = FakeAppForegroundObserver()
    val observer = BackendPollingConnectionObserver(
        networkObserver = internet,
        backendReachability = backend,
        probeRequests = probeRequests,
        scope = scope,
        appForeground = appForeground,
    )
}

private fun probeTest(block: suspend TestScope.(ObserverProbeFixture) -> Unit) = runTest {
    this.block(ObserverProbeFixture(backgroundScope))
}
