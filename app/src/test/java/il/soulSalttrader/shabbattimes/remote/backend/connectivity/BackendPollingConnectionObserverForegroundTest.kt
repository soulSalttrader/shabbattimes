package il.soulSalttrader.shabbattimes.remote.backend.connectivity

import il.soulSalttrader.shabbattimes.lifecycle.FakeAppForegroundObserver
import il.soulSalttrader.shabbattimes.network.observer.FakeInternetAccessObserver
import il.soulSalttrader.shabbattimes.network.observer.advanceAndRun
import il.soulSalttrader.shabbattimes.network.observer.collectValues
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.BackendUnreachable
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.Connected
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus.NoInternet
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackendPollingConnectionObserverForegroundTest : FunSpec({
    context("in the background") {
        test("should not probe the backend when the app starts in the background") {
            foregroundTest(inForeground = false) { f ->
                val status = collectValues(f.observer.status)
                runCurrent()

                advanceAndRun(5.minutes)

                f.backend.calls shouldBe 0
                status.values.shouldBeEmpty()
            }
        }

        test("should stop probing when the app goes to the background and keep the last known status") {
            foregroundTest { f ->
                val status = collectValues(f.observer.status)
                runCurrent()

                f.foreground.setInForeground(false)
                advanceAndRun(5.minutes)

                f.backend.calls shouldBe 1
                status.values shouldContainExactly listOf(Connected)
            }
        }

        // The internet callback is cheap and passive: it is not gated, only the probing is.
        test("should still report lost internet while in the background") {
            foregroundTest { f ->
                val status = collectValues(f.observer.status)
                runCurrent()
                f.foreground.setInForeground(false)
                runCurrent()

                f.internet.setConnected(false)
                runCurrent()

                status.values shouldContainExactly listOf(Connected, NoInternet)
            }
        }

        test("should not act on a failed request reported in the background") {
            foregroundTest { f ->
                collectValues(f.observer.status)
                runCurrent()
                f.foreground.setInForeground(false)
                runCurrent()

                f.probeRequests.requestProbe()
                advanceAndRun(1.minutes)

                f.backend.calls shouldBe 1
            }
        }
    }

    context("returning to the foreground") {
        test("should probe at once and report what changed in the meantime") {
            foregroundTest { f ->
                val status = collectValues(f.observer.status)
                runCurrent()
                f.foreground.setInForeground(false)
                runCurrent()
                f.backend.reachable = false
                advanceAndRun(5.minutes)
                status.values shouldContainExactly listOf(Connected) // nothing was checked meanwhile

                f.foreground.setInForeground(true)
                runCurrent() // no virtual time passes

                status.values shouldContainExactly listOf(Connected, BackendUnreachable)
                f.backend.calls shouldBe 2
            }
        }

        test("should not restart probing when the foreground is reported again") {
            foregroundTest { f ->
                collectValues(f.observer.status)
                runCurrent()

                f.foreground.setInForeground(true)
                runCurrent()

                f.backend.calls shouldBe 1
            }
        }

        // A report made in the background must not turn into an extra probe the moment the app returns.
        test("should not probe twice for a report made while in the background") {
            foregroundTest { f ->
                collectValues(f.observer.status)
                runCurrent()
                f.foreground.setInForeground(false)
                runCurrent()
                f.probeRequests.requestProbe()

                f.foreground.setInForeground(true)
                runCurrent()
                advanceAndRun(10.seconds)

                f.backend.calls shouldBe 2 // the first probe, and the one on return: nothing more
            }
        }
    }
})

private class ObserverForegroundFixture(scope: CoroutineScope, inForeground: Boolean) {
    val internet = FakeInternetAccessObserver(initialConnected = true)
    val backend = FakeBackendReachabilityChecker()
    val probeRequests = BackendProbeRequests()
    val foreground = FakeAppForegroundObserver(initiallyInForeground = inForeground)
    val observer = BackendPollingConnectionObserver(
        networkObserver = internet,
        backendReachability = backend,
        probeRequests = probeRequests,
        appForeground = foreground,
        scope = scope,
    )
}

private fun foregroundTest(
    inForeground: Boolean = true,
    block: suspend TestScope.(ObserverForegroundFixture) -> Unit,
) = runTest {
    this.block(ObserverForegroundFixture(backgroundScope, inForeground))
}
