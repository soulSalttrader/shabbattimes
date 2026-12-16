package il.soulSalttrader.shabbattimes.ui.viewModel

import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.ui.event.ShabbatEvent
import il.soulSalttrader.shabbattimes.ui.shabbat.ShabbatUiState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk

class ShabbatRefreshEventTest : FunSpec({
    context("refresh events") {
        test("should show the spinner when a refresh is requested") {
            val state = ShabbatEvent.RefreshRequested.reducer reduce ShabbatUiState()

            state.isRefreshing shouldBe true
        }

        test("should hide the spinner when a refresh is finished") {
            val state = ShabbatEvent.RefreshFinished.reducer reduce ShabbatUiState(isRefreshing = true)

            state.isRefreshing shouldBe false
        }

        test("should keep the spinner when entries are loaded during a refresh") {
            val loaded = ShabbatEvent.ShabbatEntryLoaded(
                savedLocations = emptyList(),
                currentLocation = CurrentLocationState.Idle,
                halachicTimes = emptyList(),
                permission = mockk(relaxed = true),
            )

            (loaded.reducer reduce ShabbatUiState(isRefreshing = true)).isRefreshing shouldBe true
        }
    }
})
