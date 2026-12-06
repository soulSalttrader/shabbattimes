package il.soulSalttrader.shabbattimes.network.observer

import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/** Live view of everything a collector received so far. */
internal class Collected<T>(val values: List<T>, private val job: Job) {
    fun cancel() = job.cancel()
}

/**
 * Collects [flow] in the background of this test. The collector is unconfined so values show up in
 * [Collected.values] the moment they are emitted; the flow's own upstream still runs on virtual time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> TestScope.collectValues(flow: Flow<T>): Collected<T> {
    val values = mutableListOf<T>()
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.toList(values) }
    return Collected(values, job)
}

/** Moves virtual time forward AND runs the tasks that become due exactly at the new time. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.advanceAndRun(duration: Duration) {
    advanceTimeBy(duration)
    runCurrent()
}
