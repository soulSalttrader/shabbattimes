package il.soulSalttrader.shabbattimes.network.observer

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DebouncedInternetAccessObserverTest : FunSpec({
    context("debouncing") {
        test("should hold a value back until the debounce window has passed") {
            observerTest { source, observed ->
                source.emit(true)

                advanceAndRun(DEBOUNCE - 1.milliseconds)
                observed.values.shouldBeEmpty()

                advanceAndRun(1.milliseconds)
                observed.values shouldContainExactly listOf(true)
            }
        }

        test("should publish a drop that outlasts the debounce window") {
            observerTest { source, observed ->
                source.emit(true)
                advanceAndRun(DEBOUNCE)

                source.emit(false)
                advanceAndRun(DEBOUNCE)

                observed.values shouldContainExactly listOf(true, false)
            }
        }
    }

    context("deduplication") {
        // Fails with `.distinctUntilChanged().debounce()`: the dip passes the upstream distinct,
        // debounce then emits the final `true` again, and SharedFlow does not dedupe.
        test("should not re-emit the previous value when a short dip settles back to it") {
            observerTest { source, observed ->
                source.emit(true)
                advanceAndRun(DEBOUNCE)

                source.emit(false)
                advanceAndRun(SHORT_DIP)
                source.emit(true)
                advanceAndRun(DEBOUNCE)

                observed.values shouldContainExactly listOf(true)
            }
        }

        test("should publish every real transition exactly once") {
            observerTest { source, observed ->
                source.emit(true)
                advanceAndRun(DEBOUNCE)
                source.emit(false)
                advanceAndRun(DEBOUNCE)
                source.emit(true)
                advanceAndRun(DEBOUNCE)

                observed.values shouldContainExactly listOf(true, false, true)
            }
        }
    }
})

private fun observerTest(
    block: suspend TestScope.(FakeInternetAccessSource, Collected<Boolean>) -> Unit,
) = runTest {
    val source = FakeInternetAccessSource()
    val observer = DebouncedInternetAccessObserver(source, backgroundScope)
    this.block(source, collectValues(observer.hasInternetAccess))
}

private val DEBOUNCE = DebouncedInternetAccessObserver.DEBOUNCE_MS.milliseconds
private val SHORT_DIP = 100.milliseconds
