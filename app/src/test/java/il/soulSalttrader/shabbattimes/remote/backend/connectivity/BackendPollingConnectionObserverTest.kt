package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.lifecycle.FakeAppForegroundObserver
import il.soulSalttrader.shabbattimes.network.observer.FakeInternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.advanceAndRun
import il.soulSalttrader.shabbattimes.network.observer.collectValues
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.BackendUnreachable
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.Connected
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.NoInternet
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendPollingConnectionObserver.Companion.HEALTHY_POLL_INTERVAL
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendPollingConnectionObserver.Companion.UNREACHABLE_POLL_INTERVAL
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackendPollingConnectionObserverTest : FunSpec({
    context("without internet") {
        test("should report NoInternet and never probe the server") {
            connectionTest { f ->
                f.network.setConnected(false)
                val status = collectValues(f.observer.status)

                runCurrent()
                advanceAndRun(5.minutes)

                status.values shouldContainExactly listOf(NoInternet)
                f.server.calls shouldBe 0
            }
        }
    }

    context("with internet") {
        test("should report Connected when the server answers") {
            connectionTest { f ->
                f.network.setConnected(true)
                val status = collectValues(f.observer.status)

                runCurrent()

                status.values shouldContainExactly listOf(Connected)
            }
        }

        test("should report BackendUnreachable when the server does not answer") {
            connectionTest { f ->
                f.server.reachable = false
                f.network.setConnected(true)
                val status = collectValues(f.observer.status)

                runCurrent()

                status.values shouldContainExactly listOf(BackendUnreachable)
            }
        }
    }

    context("server availability changes while internet stays on") {
        test("should notice the server going down at the next healthy poll") {
            connectionTest { f ->
                f.network.setConnected(true)
                val status = collectValues(f.observer.status)
                runCurrent()
                f.server.reachable = false

                advanceAndRun(HEALTHY_POLL_INTERVAL - 1.milliseconds)
                status.values shouldContainExactly listOf(Connected)

                advanceAndRun(1.milliseconds)
                status.values shouldContainExactly listOf(Connected, BackendUnreachable)
            }
        }

        test("should retry faster while unreachable and recover as soon as the server is back") {
            connectionTest { f ->
                f.server.reachable = false
                f.network.setConnected(true)
                val status = collectValues(f.observer.status)
                runCurrent()
                f.server.reachable = true

                advanceAndRun(UNREACHABLE_POLL_INTERVAL - 1.milliseconds)
                status.values shouldContainExactly listOf(BackendUnreachable)

                advanceAndRun(1.milliseconds)
                status.values shouldContainExactly listOf(BackendUnreachable, Connected)
            }
        }

        test("should not re-emit while the status is unchanged") {
            connectionTest { f ->
                f.network.setConnected(true)
                val status = collectValues(f.observer.status)

                runCurrent()
                advanceAndRun(2.minutes)

                status.values shouldContainExactly listOf(Connected)
                f.server.calls shouldBeGreaterThan 1 // it kept polling, it just had nothing new to say
            }
        }
    }

    context("internet changes") {
        test("should drop to NoInternet and stop polling when internet is lost") {
            connectionTest { f ->
                f.network.setConnected(true)
                val status = collectValues(f.observer.status)
                runCurrent()

                f.network.setConnected(false)
                runCurrent()
                val callsAtLoss = f.server.calls
                advanceAndRun(5.minutes)

                status.values shouldContainExactly listOf(Connected, NoInternet)
                f.server.calls shouldBe callsAtLoss
            }
        }

        test("should probe immediately when internet returns") {
            connectionTest { f ->
                f.network.setConnected(true)
                val status = collectValues(f.observer.status)
                runCurrent()
                f.network.setConnected(false)
                runCurrent()

                f.network.setConnected(true)
                runCurrent() // no time advanced: must not wait for the next poll interval

                status.values shouldContainExactly listOf(Connected, NoInternet, Connected)
                f.server.calls shouldBe 2
            }
        }

        test("should not restart polling when the same internet state is reported again") {
            connectionTest { f ->
                f.network.setConnected(true)
                collectValues(f.observer.status)
                runCurrent()

                f.network.setConnected(true)
                runCurrent()

                f.server.calls shouldBe 1
            }
        }
    }

    context("sharing") {
        test("should not replay a stale status to a collector that arrives after sharing stopped") {
            connectionTest { f ->
                f.network.setConnected(true)
                val first = collectValues(f.observer.status)
                runCurrent()
                first.values shouldContainExactly listOf(Connected)

                first.cancel()
                advanceAndRun(10.seconds) // longer than the stop timeout: upstream stops, replay cache is reset
                f.server.reachable = false

                val late = collectValues(f.observer.status)
                runCurrent()

                late.values shouldContainExactly listOf(BackendUnreachable)
            }
        }
    }
})

private class PollingConnectionFixture(scope: CoroutineScope) {
    val network = FakeInternetAccessObserver()
    val server = FakeBackendReachabilityChecker()
    val probeRequests = BackendProbeRequests()
    val appForeground = FakeAppForegroundObserver()
    val observer = BackendPollingConnectionObserver(
        networkObserver = network,
        backendReachability = server,
        probeRequests = probeRequests,
        scope = scope,
        appForeground = appForeground,
    )
}

private fun connectionTest(block: suspend TestScope.(PollingConnectionFixture) -> Unit) = runTest {
    this.block(PollingConnectionFixture(backgroundScope))
}
