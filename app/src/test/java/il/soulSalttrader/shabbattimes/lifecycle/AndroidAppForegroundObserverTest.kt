package il.soulSalttrader.shabbattimes.lifecycle

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import il.soulSalttrader.shabbattimes.network.observer.collectValues
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AndroidAppForegroundObserverTest : FunSpec({
    context("before and while the process is visible") {
        test("should not be in the foreground before anything is visible") {
            runTest {
                val owner = TestLifecycleOwner()

                val foreground = collectValues(AndroidAppForegroundObserver(owner.lifecycle).isInForeground)
                runCurrent()

                foreground.values shouldContainExactly listOf(false)
            }
        }

        test("should be in the foreground from STARTED on") {
            runTest {
                val owner = TestLifecycleOwner()
                val foreground = collectValues(AndroidAppForegroundObserver(owner.lifecycle).isInForeground)

                owner.registry.currentState = Lifecycle.State.CREATED
                owner.registry.currentState = Lifecycle.State.STARTED
                runCurrent()

                foreground.values shouldContainExactly listOf(false, true)
            }
        }

        test("should leave the foreground when the process stops being visible") {
            runTest {
                val owner = TestLifecycleOwner()
                val foreground = collectValues(AndroidAppForegroundObserver(owner.lifecycle).isInForeground)

                owner.registry.currentState = Lifecycle.State.RESUMED
                owner.registry.currentState = Lifecycle.State.CREATED
                runCurrent()

                foreground.values shouldContainExactly listOf(false, true, false)
            }
        }
    }

    context("reporting") {
        test("should report a change once, not every lifecycle step") {
            runTest {
                val owner = TestLifecycleOwner()
                val foreground = collectValues(AndroidAppForegroundObserver(owner.lifecycle).isInForeground)

                // CREATED -> STARTED -> RESUMED: three states, only one of them is a change for us.
                owner.registry.currentState = Lifecycle.State.CREATED
                owner.registry.currentState = Lifecycle.State.STARTED
                owner.registry.currentState = Lifecycle.State.RESUMED
                runCurrent()

                foreground.values shouldContainExactly listOf(false, true)
            }
        }
    }
})

private class TestLifecycleOwner : LifecycleOwner {
    val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry
}
