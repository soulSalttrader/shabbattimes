package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.remote.backend.connectivity.BackendConnectionStatus
import il.soulSalttrader.shabbattimes.telAvivLocation
import il.soulSalttrader.shabbattimes.ui.effect.UiEffect
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle

@OptIn(ExperimentalCoroutinesApi::class)
class ShabbatViewModelRefreshFailureTest : FunSpec({
    resetMainAfterSpec()

    context("when a refresh throws") {
        test("should keep refreshing when the preferences change") {
            vmTest { f ->
                f.throwOnLoadsWith(unexpectedError())
                subscribeToHalachicTimes(f) // first refresh throws
                f.shouldHaveEscapedUseCase(callsBefore = 0)
                f.stopThrowing()

                f.preferences.value = mockk(relaxed = true)
                advanceUntilIdle()

                f.solarTimes.callCount shouldBe CALLS_PER_LOAD
            }
        }

        test("should keep refreshing when the saved locations change") {
            vmTest { f ->
                f.throwOnLoadsWith(unexpectedError())
                subscribeToHalachicTimes(f)
                f.shouldHaveEscapedUseCase(callsBefore = 0)
                f.stopThrowing()

                f.savedLocations.value = listOf(telAvivLocation())
                advanceUntilIdle()

                f.solarTimes.callCount shouldBe CALLS_PER_LOAD
            }
        }

        test("should keep the last successful list instead of clearing it") {
            vmTest { f ->
                subscribeToHalachicTimes(f)
                val loaded = f.vm.halachicTimesFlow.value
                withClue("precondition: the initial load must succeed") { loaded.shouldNotBeEmpty() }
                val callsBefore = f.solarTimes.callCount
                f.throwOnLoadsWith(unexpectedError())

                f.preferences.value = mockk(relaxed = true)
                advanceUntilIdle()

                f.shouldHaveEscapedUseCase(callsBefore)
                f.vm.halachicTimesFlow.value shouldBe loaded
            }
        }

        test("should reload on reconnect after a failed refresh and produce a normal result again") {
            vmTest(initialStatus = BackendConnectionStatus.BackendUnreachable) { f ->
                subscribeToHalachicTimes(f)
                val loaded = f.vm.halachicTimesFlow.value
                withClue("precondition: the initial load must succeed") { loaded.shouldNotBeEmpty() }
                val callsAfterInitialLoad = f.solarTimes.callCount

                // reload #1 throws: BackendUnreachable -> Connected triggers reloadTrigger
                f.throwOnLoadsWith(unexpectedError())
                f.connection.setStatus(BackendConnectionStatus.Connected)
                advanceUntilIdle()
                f.shouldHaveEscapedUseCase(callsAfterInitialLoad)
                f.vm.halachicTimesFlow.value shouldBe loaded // state kept, nothing escaped

                // reload #2 succeeds: the stream must still be alive
                f.stopThrowing()
                f.connection.setStatus(BackendConnectionStatus.BackendUnreachable)
                advanceUntilIdle()
                f.connection.setStatus(BackendConnectionStatus.Connected)
                advanceUntilIdle()

                (f.solarTimes.callCount - callsAfterInitialLoad) shouldBe CALLS_PER_LOAD
                f.vm.halachicTimesFlow.value.shouldNotBeEmpty()
            }
        }
    }

    context("failure reporting") {
        test("should show a toast for every failed refresh, not only the first") {
            vmTest { f ->
                val effects = collectEffects(f)
                f.throwOnLoadsWith(unexpectedError())
                subscribeToHalachicTimes(f) // failure 1

                f.preferences.value = mockk(relaxed = true)
                advanceUntilIdle() // failure 2

                f.shouldHaveEscapedUseCase(callsBefore = 0)
                effects.filterIsInstance<UiEffect.ShowToast>() shouldHaveSize 2
            }
        }
    }
})
