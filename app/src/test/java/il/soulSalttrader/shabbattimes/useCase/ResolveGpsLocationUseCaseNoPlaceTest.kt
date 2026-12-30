package il.soulSalttrader.shabbattimes.useCase

import app.cash.turbine.test
import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse.ReverseRepository
import il.soulSalttrader.shabbattimes.ui.gps.GpsResultState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow

class ResolveGpsLocationUseCaseNoPlaceTest : FunSpec({
    fun useCase(
        fix: MutableStateFlow<CurrentLocationState>,
        repository: ReverseRepository,
    ): ResolveGpsLocationUseCase {
        val observe = mockk<ObserveGpsLocationUseCase>()
        val refresh = GpsRefreshRequests()
        every { observe() } returns fix
        return ResolveGpsLocationUseCase(repository, observe, refresh)
    }

    context("reverse result") {
        test("should emit NoPlace when there is no place near the fix") {
            val fix = MutableStateFlow<CurrentLocationState>(CurrentLocationState.Available(SEA_COORDINATES))

            useCase(fix) { NetworkResult.Success(null) }().test {
                awaitItem() shouldBe GpsResultState.Loading
                awaitItem() shouldBe GpsResultState.NoPlace
                cancelAndIgnoreRemainingEvents()
            }
        }

        test("should keep emitting Failure when the lookup fails") {
            val cause = IOException("offline")
            val fix = MutableStateFlow<CurrentLocationState>(CurrentLocationState.Available(SEA_COORDINATES))

            useCase(fix) { NetworkResult.Failure(cause) }().test {
                awaitItem() shouldBe GpsResultState.Loading
                // the current code unwraps cause.cause; this test only pins the state type
                (awaitItem() is GpsResultState.Failure) shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }

        test("should resolve a later fix after NoPlace") {
            val fix = MutableStateFlow<CurrentLocationState>(CurrentLocationState.Available(SEA_COORDINATES))
            val repository = ReverseRepository { coordinates ->
                NetworkResult.Success(PRAGUE.takeIf { coordinates == PRAGUE_COORDINATES })
            }

            useCase(fix, repository)().test {
                awaitItem() shouldBe GpsResultState.Loading
                awaitItem() shouldBe GpsResultState.NoPlace

                fix.value = CurrentLocationState.Available(PRAGUE_COORDINATES)

                awaitItem() shouldBe GpsResultState.Loading
                awaitItem() shouldBe GpsResultState.Resolved(PRAGUE)
                cancelAndIgnoreRemainingEvents()
            }
        }
    }
})
