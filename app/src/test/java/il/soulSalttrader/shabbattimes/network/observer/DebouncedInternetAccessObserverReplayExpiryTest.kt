package il.soulSalttrader.shabbattimes.network.observer

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DebouncedInternetAccessObserverReplayExpiryTest : FunSpec({
    context("after sharing has stopped") {
        test("should not replay a stale value to a subscriber that arrives later") {
            expiryTest { f ->
                val first = collectValues(f.observer.hasInternetAccess)
                f.source.emit(true)
                advanceAndRun(DEBOUNCE)
                first.cancel()
                advanceAndRun(STOP_TIMEOUT)
                f.source.emit(false) // the world changed while nobody was watching

                val late = collectValues(f.observer.hasInternetAccess)
                runCurrent()
                late.values.shouldBeEmpty() // nothing stale, however briefly

                advanceAndRun(DEBOUNCE)
                late.values shouldContainExactly listOf(false)
            }
        }

        // With a stale replay the subscriber gets `true` at once and then the restarted upstream's own `true`.
        test("should not repeat an unchanged value after a restart") {
            expiryTest { f ->
                val first = collectValues(f.observer.hasInternetAccess)
                f.source.emit(true)
                advanceAndRun(DEBOUNCE)
                first.cancel()
                advanceAndRun(STOP_TIMEOUT)

                val late = collectValues(f.observer.hasInternetAccess)
                advanceAndRun(DEBOUNCE)

                late.values shouldContainExactly listOf(true)
            }
        }
    }
})

private val DEBOUNCE = DebouncedInternetAccessObserver.DEBOUNCE_MS.milliseconds
private val STOP_TIMEOUT = DebouncedInternetAccessObserver.STOP_TIMEOUT_MS.milliseconds

private class ObserverReplayFixture(scope: CoroutineScope) {
    val source = FakeInternetAccessSource()
    val observer = DebouncedInternetAccessObserver(source, scope)
}

private fun expiryTest(block: suspend TestScope.(ObserverReplayFixture) -> Unit) = runTest {
    this.block(ObserverReplayFixture(backgroundScope))
}
