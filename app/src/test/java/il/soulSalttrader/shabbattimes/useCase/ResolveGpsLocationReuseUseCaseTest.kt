package il.soulSalttrader.shabbattimes.useCase

import app.cash.turbine.test
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.model.ResolvedLocation
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.ui.gps.GpsResultState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow

private val NEARBY = Coordinates(50.0925, 14.4213) // ~0.56 km north of Prague
private val FAR = Coordinates(50.1075, 14.4213) // ~2.2 km north of Prague

class ResolveGpsLocationReuseUseCaseTest : FunSpec({
    class Harness(var answer: NetworkResult<ResolvedLocation?> = NetworkResult.Success(PRAGUE)) {
        var calls = 0
        val fix = MutableStateFlow<CurrentLocationState>(CurrentLocationState.Available(PRAGUE_COORDINATES))
        val refresh = GpsRefreshRequests()
        private val observe = mockk<ObserveGpsLocationUseCase>().also { every { it() } returns fix }
        val useCase = ResolveGpsLocationUseCase({ calls++; answer }, observe, refresh)

        suspend fun collect(vararg expected: GpsResultState) {
            useCase().test {
                expected.forEach { awaitItem() shouldBe it }
                cancelAndIgnoreRemainingEvents()
            }
        }

        suspend fun resolveOnce() = collect(GpsResultState.Loading, GpsResultState.Resolved(PRAGUE))
    }

    context("reusing the latest answer") {
        test("should not reload when resubscribed") {
            val h = Harness()
            h.resolveOnce()

            h.collect(GpsResultState.Resolved(PRAGUE))
            h.calls shouldBe 1
        }

        test("should show the answer while waiting for a fix") {
            val h = Harness()
            h.resolveOnce()
            h.fix.value = CurrentLocationState.Fetching

            h.collect(GpsResultState.Resolved(PRAGUE))
        }

        test("should not reload for a fix within 1 km") {
            val h = Harness()
            h.resolveOnce()
            h.fix.value = CurrentLocationState.Available(NEARBY)

            h.collect(GpsResultState.Resolved(PRAGUE))
            h.calls shouldBe 1
        }

        test("should reuse NoPlace") {
            val h = Harness(NetworkResult.Success(null))
            h.collect(GpsResultState.Loading, GpsResultState.NoPlace)

            h.collect(GpsResultState.NoPlace)
            h.calls shouldBe 1
        }
    }

    context("reloading") {
        test("should reload after moving more than 1 km") {
            val h = Harness()
            h.resolveOnce()
            h.fix.value = CurrentLocationState.Available(FAR)

            h.resolveOnce()
            h.calls shouldBe 2
        }

        test("should reload the same fix after a refresh request") {
            val h = Harness()
            h.resolveOnce()
            h.refresh.request()

            h.resolveOnce()
            h.calls shouldBe 2
        }

        test("should never reuse a failure") {
            val cause = IOException()
            val h = Harness(NetworkResult.Failure(cause))
            h.useCase().test {
                awaitItem() shouldBe GpsResultState.Loading
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            h.answer = NetworkResult.Success(PRAGUE)

            h.resolveOnce()
            h.calls shouldBe 2
        }
    }
})
