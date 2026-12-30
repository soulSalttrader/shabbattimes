package il.soulSalttrader.shabbattimes.ui.viewModel

import androidx.lifecycle.viewModelScope
import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.asFreshLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
import io.kotest.core.spec.style.FunSpec
import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** Call once at the top of every spec that uses [vmTest]: Main is reset once, after the whole spec. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun FunSpec.resetMainAfterSpec() {
    afterSpec { Dispatchers.resetMain() }
}

/**
 * Runs [block] against a fresh ViewModel on a fresh scheduler.
 *
 * - Main is set to THIS test's scheduler before the ViewModel is created, inside the test, so no hook ordering
 *   can leave it unset. It is deliberately not reset here (see [resetMainAfterSpec]): resetting at the end of a
 *   test leaves a window in which a late dispatch through viewModelScope throws.
 * - `runTest(TestCoroutineScheduler())` gives every test its own scheduler. Without it, runTest would adopt the
 *   scheduler of whichever Main dispatcher is still set from the previous test.
 * - The `check` turns a silent failure into a loud one: with lifecycle-viewmodel 2.8+, a viewModelScope created
 *   while Main is unset quietly falls back to a real-thread dispatcher. Its coroutines then run outside the test
 *   scheduler and every assertion sees "nothing happened yet" (for example `callCount` 0).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun vmTest(
    initialStatus: BackendConnectionStatus? = BackendConnectionStatus.Connected,
    decorate: (SolarTimesRepository) -> SolarTimesLookup = { it.asFreshLookup() },
    block: suspend TestScope.(Fixture) -> Unit,
) = runTest(TestCoroutineScheduler()) {
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    val fixture = Fixture(initialStatus, decorate)
    try {
        check(fixture.vm.viewModelScope.coroutineContext[ContinuationInterceptor] != null) {
            "viewModelScope has no dispatcher: Dispatchers.Main was not set when the ViewModel was created"
        }
        block(fixture)
    } finally {
        fixture.vm.viewModelScope.cancel()
    }
}
