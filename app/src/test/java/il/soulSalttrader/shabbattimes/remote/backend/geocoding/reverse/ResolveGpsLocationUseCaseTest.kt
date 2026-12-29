package il.soulSalttrader.shabbattimes.remote.backend.geocoding.reverse

import app.cash.turbine.test
import il.soulSalttrader.shabbattimes.jerusalemLocation
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.CurrentLocationState
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.toResolvedLocation
import il.soulSalttrader.shabbattimes.ui.gps.GpsResultState
import il.soulSalttrader.shabbattimes.useCase.GpsRefreshRequests
import il.soulSalttrader.shabbattimes.useCase.ObserveGpsLocationUseCase
import il.soulSalttrader.shabbattimes.useCase.ResolveGpsLocationUseCase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow

class ResolveGpsLocationUseCaseTest : FunSpec({
    val brno = Coordinates(49.1951, 16.6068)
    val prague = Coordinates(50.0755, 14.4378)
    val resolved = jerusalemLocation().toResolvedLocation()

    lateinit var repository: FakeReverseRepository
    lateinit var gps: MutableStateFlow<CurrentLocationState>
    lateinit var useCase: ResolveGpsLocationUseCase
    lateinit var refresh: GpsRefreshRequests

    beforeTest {
        repository = FakeReverseRepository()
        gps = MutableStateFlow(CurrentLocationState.Available(brno))
        val observe = mockk<ObserveGpsLocationUseCase>()
        refresh = GpsRefreshRequests()
        every { observe() } returns gps
        useCase = ResolveGpsLocationUseCase(
            repository,
            observe,
            refresh,
        )
    }

    context("without coordinates") {
        test("should be Idle while GPS is idle") {
            gps.value = CurrentLocationState.Idle

            useCase().test { awaitItem() shouldBe GpsResultState.Idle }
        }

        test("should be Loading while GPS is fetching") {
            gps.value = CurrentLocationState.Fetching

            useCase().test { awaitItem() shouldBe GpsResultState.Loading }
        }
    }

    context("with coordinates") {
        test("should resolve the location") {
            repository.answer = { NetworkResult.Success(resolved) }

            useCase().test {
                awaitItem() shouldBe GpsResultState.Loading
                awaitItem() shouldBe GpsResultState.Resolved(resolved)
            }
        }

        test("should report a failed lookup with its cause") {
            val cause = IOException("offline")
            repository.answer = { NetworkResult.Failure(cause) }

            useCase().test {
                awaitItem() shouldBe GpsResultState.Loading
                awaitItem() shouldBe GpsResultState.Failure(cause)
            }
        }

        test("should report no place as a failure without a cause") {
            useCase().test {
                awaitItem() shouldBe GpsResultState.Loading
                awaitItem() shouldBe GpsResultState.NoPlace
            }
        }

        test("should cancel a pending lookup when the coordinates change") {
            val cancelled = CompletableDeferred<Unit>()
            repository.answer = { coordinates ->
                if (coordinates == brno) {
                    try {
                        awaitCancellation()
                    } finally {
                        cancelled.complete(Unit)
                    }
                }
                NetworkResult.Success(resolved)
            }

            useCase().test {
                awaitItem() shouldBe GpsResultState.Loading
                gps.value = CurrentLocationState.Available(prague)
                awaitItem() shouldBe GpsResultState.Resolved(resolved)
                cancelled.isCompleted shouldBe true
            }
        }
    }
})
