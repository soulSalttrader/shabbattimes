package il.soulSalttrader.shabbattimes.network.observer

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DebouncedInternetAccessObserverSharingSpec : FunSpec({
    context("source subscription lifetime") {
        test("should keep collecting the source while someone is subscribed") {
            sharingTest { f ->
                collectValues(f.observer.hasInternetAccess)
                runCurrent()

                advanceAndRun(STOP_TIMEOUT * 2)

                f.source.activeCollectors shouldBe 1
            }
        }

        test("should keep collecting the source during the grace period after the last subscriber leaves") {
            sharingTest { f ->
                val subscriber = collectValues(f.observer.hasInternetAccess)
                runCurrent()

                subscriber.cancel()
                advanceAndRun(STOP_TIMEOUT - 1.milliseconds)

                f.source.activeCollectors shouldBe 1
            }
        }

        test("should stop collecting the source once the grace period has elapsed") {
            sharingTest { f ->
                val subscriber = collectValues(f.observer.hasInternetAccess)
                runCurrent()

                subscriber.cancel()
                advanceAndRun(STOP_TIMEOUT)

                f.source.activeCollectors shouldBe 0
            }
        }

        test("should not restart the source when a subscriber returns within the grace period") {
            sharingTest { f ->
                val first = collectValues(f.observer.hasInternetAccess)
                runCurrent()

                first.cancel()
                advanceAndRun(STOP_TIMEOUT / 2)
                collectValues(f.observer.hasInternetAccess)
                advanceAndRun(STOP_TIMEOUT * 2)

                f.source.collections shouldBe 1
                f.source.activeCollectors shouldBe 1
            }
        }
    }

    context("sharing between subscribers") {
        test("should replay the latest value to a subscriber that arrives late") {
            sharingTest { f ->
                collectValues(f.observer.hasInternetAccess)
                f.source.emit(true)
                advanceAndRun(DEBOUNCE)

                val late = collectValues(f.observer.hasInternetAccess)
                runCurrent() // no virtual time passes: the value must not wait for another debounce window

                late.values shouldContainExactly listOf(true)
            }
        }

        // One platform callback registration no matter how many collectors there are.
        test("should serve several subscribers from a single source subscription") {
            sharingTest { f ->
                val first = collectValues(f.observer.hasInternetAccess)
                val second = collectValues(f.observer.hasInternetAccess)

                f.source.emit(true)
                advanceAndRun(DEBOUNCE)

                f.source.collections shouldBe 1
                first.values shouldContainExactly listOf(true)
                second.values shouldContainExactly listOf(true)
            }
        }
    }
})

private class Fixture(scope: CoroutineScope) {
    val source = FakeInternetAccessSource()
    val observer = DebouncedInternetAccessObserver(source, scope)
}

private fun sharingTest(block: suspend TestScope.(Fixture) -> Unit) = runTest {
    this.block(Fixture(backgroundScope))
}

private val DEBOUNCE = DebouncedInternetAccessObserver.DEBOUNCE_MS.milliseconds
private val STOP_TIMEOUT = DebouncedInternetAccessObserver.STOP_TIMEOUT_MS.milliseconds
