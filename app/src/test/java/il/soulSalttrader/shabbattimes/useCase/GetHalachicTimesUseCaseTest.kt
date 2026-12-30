package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.core.domain.model.TimeState
import il.soulSalttrader.shabbattimes.core.domain.resolveCandleLighting
import il.soulSalttrader.shabbattimes.core.domain.resolveHavdalah
import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures.toTimeState
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

class GetHalachicTimesUseCaseTest : FunSpec({
    val preferences = HalachicTimesFixtures.preferences()

    context("when solar times are available") {
        test("should return one success carrying the location's coordinates") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimesAvailableFor(brno)

            val results = harness.useCase(listOf(brno.location), preferences)

            results shouldHaveSize 1
            results.single().successData().coordinates shouldBe brno.location.coordinates
        }

        test("should request solar times for the upcoming Friday and Saturday using the location's coordinates and time zone") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimesAvailableFor(brno)

            harness.useCase(listOf(brno.location), preferences)

            coVerify(exactly = 1) { harness.repository.getSolarTimes(brno.startQuery) }
            coVerify(exactly = 1) { harness.repository.getSolarTimes(brno.endQuery) }
        }

        test("should resolve candle lighting from the start-event solar times") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimesAvailableFor(brno)

            val times = harness.useCase(listOf(brno.location), preferences).single().successData()

            times.candleLighting shouldBe brno.startSolar.resolveCandleLighting(preferences, brno.location.timeZoneId)
        }

        test("should resolve a fixed-offset havdalah from the end-event solar times") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimesAvailableFor(brno)

            val times = harness.useCase(listOf(brno.location), preferences).single().successData()

            times.havdalah shouldBe brno.endSolar.resolveHavdalah(preferences, brno.startQuery, harness.calculator)
        }

        test("should compute a solar-depression havdalah via the calculator with the end-event solar times and the location's coordinates") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val criterion = HalachicTimesFixtures.solarHavdalah
            val solarPreferences = HalachicTimesFixtures.preferences(havdalahCriterion = criterion)
            val calculated = Instant.parse("2026-12-05T15:40:00Z")

            harness.givenSolarTimesAvailableFor(brno)

            every {
                harness.calculator.eveningTimeForDepression(
                    criterion.depression.degrees,
                    brno.endSolar,
                    brno.location.coordinates.latitude,
                    brno.location.coordinates.longitude,
                )
            } returns calculated

            val times = harness.useCase(listOf(brno.location), solarPreferences).single().successData()

            times.havdalah shouldBe calculated.toTimeState(brno.location.timeZoneId)
        }
    }

    context("when several locations are requested") {
        test("should return an empty list and call nothing for an empty input") {
            val harness = UseCaseHarness()

            val results = harness.useCase(emptyList(), preferences)

            results.shouldBeEmpty()
            coVerify(exactly = 0) { harness.repository.getSolarTimes(any()) }
        }

        test("should return results in the order of the input even when a later location finishes first") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val jerusalem = HalachicTimesFixtures.jerusalem()
            harness.givenSolarTimesAvailableFor(jerusalem)
            coEvery { harness.repository.getSolarTimes(brno.startQuery) } coAnswers {
                delay(100.milliseconds) // Brno is the slowest, Jerusalem completes first
                NetworkResult.Success(brno.startSolar)
            }
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))

            val results = harness.useCase(listOf(brno.location, jerusalem.location), preferences)

            results.map { it.successData().coordinates } shouldBe
                listOf(brno.location.coordinates, jerusalem.location.coordinates)
        }

        test("should resolve every location from its own solar times") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val jerusalem = HalachicTimesFixtures.jerusalem()
            harness.givenSolarTimesAvailableFor(brno, jerusalem)

            val results = harness.useCase(listOf(brno.location, jerusalem.location), preferences)

            results.map { it.successData().candleLighting } shouldBe listOf(
                brno.startSolar.resolveCandleLighting(preferences, brno.location.timeZoneId),
                jerusalem.startSolar.resolveCandleLighting(preferences, jerusalem.location.timeZoneId),
            )
        }

        test("should not let a failing location affect the others") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val jerusalem = HalachicTimesFixtures.jerusalem()
            harness.givenSolarTimes(brno.startQuery, NetworkResult.Failure(IOException("no network")))
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))
            harness.givenSolarTimesAvailableFor(jerusalem)

            val results = harness.useCase(listOf(brno.location, jerusalem.location), preferences)

            results shouldHaveSize 2
            results[0].failureCause()
            results[1].successData().coordinates shouldBe jerusalem.location.coordinates
        }
    }

    context("when the repository returns a failure") {
        test("should return a failure when the start-event request fails") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimes(brno.startQuery, NetworkResult.Failure(IOException("start failed")))
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))

            val results = harness.useCase(listOf(brno.location), preferences)

            results.single().failureCause() // fails the test if the result is a Success
        }

        test("should return a failure when the end-event request fails") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimes(brno.startQuery, NetworkResult.Success(brno.startSolar))
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Failure(IOException("end failed")))

            val results = harness.useCase(listOf(brno.location), preferences)

            results.single().failureCause()
        }

        test("should keep the repository's original exception as the failure cause") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val original = IOException("solar times unavailable")
            harness.givenSolarTimes(brno.startQuery, NetworkResult.Failure(original))
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))

            val cause = harness.useCase(listOf(brno.location), preferences).single().failureCause()

            // Why not `cause shouldBeSameInstanceAs original`?
            // The exception is rethrown out of `coroutineScope { ... }` in the use case. When kotlinx.coroutines
            // stack-trace recovery is active (JVM assertions on = Gradle test tasks), it may replace the exception
            // by a *copy* of the same class and message whose `cause` is the original.
            // Identity is therefore not a stable contract, but "same type, same message, original reachable via the cause chain" is.
            cause.shouldBeInstanceOf<IOException>()
            cause.message shouldBe original.message
            cause shouldHaveInCauseChain original
        }

        test("should report the start-event cause when both requests fail") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val startError = IOException("start failed")
            val endError = IOException("end failed")
            harness.givenSolarTimes(brno.startQuery, NetworkResult.Failure(startError))
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Failure(endError))

            val cause = harness.useCase(listOf(brno.location), preferences).single().failureCause()

            cause shouldHaveInCauseChain startError
            cause.causeChain().none { it === endError } shouldBe true
        }

        test("should replace a missing cause with an IllegalStateException") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimes(brno.startQuery, NetworkResult.Failure(cause = null))
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))

            val cause = harness.useCase(listOf(brno.location), preferences).single().failureCause()

            cause.shouldBeInstanceOf<IllegalStateException>()
            cause.message shouldBe "NetworkResult.Failure without a cause"
        }

        test("should still request both solar times when one of them fails") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimes(brno.startQuery, NetworkResult.Failure(IOException("start failed")))
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))

            harness.useCase(listOf(brno.location), preferences)

            coVerify(exactly = 1) { harness.repository.getSolarTimes(brno.startQuery) }
            coVerify(exactly = 1) { harness.repository.getSolarTimes(brno.endQuery) }
        }
    }

    context("when the repository throws instead of returning a failure") {
        test("should convert the exception into a failure") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val original = IOException("socket closed")
            coEvery { harness.repository.getSolarTimes(brno.startQuery) } throws original
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))

            val cause = harness.useCase(listOf(brno.location), preferences).single().failureCause()

            cause.shouldBeInstanceOf<IOException>()
            cause shouldHaveInCauseChain original
        }

        test("should not cancel the other locations") {
            val harness = UseCaseHarness()
            val brno = HalachicTimesFixtures.brno()
            val jerusalem = HalachicTimesFixtures.jerusalem()
            coEvery { harness.repository.getSolarTimes(brno.startQuery) } throws IOException("socket closed")
            harness.givenSolarTimes(brno.endQuery, NetworkResult.Success(brno.endSolar))
            harness.givenSolarTimesAvailableFor(jerusalem)

            val results = harness.useCase(listOf(brno.location, jerusalem.location), preferences)

            results[0].failureCause()
            results[1].successData().coordinates shouldBe jerusalem.location.coordinates
        }
    }

    context("when the sun does not set or rise normally (polar locations)") {
        val polarLocations = mapOf(
            "Longyearbyen (polar night)" to { HalachicTimesFixtures.longyearbyen() },
            "Amundsen–Scott (midnight sun)" to { HalachicTimesFixtures.amundsenScott() },
        )

        polarLocations.forEach { (name, createFixture) ->
            test("should succeed with unavailable time states for $name when havdalah is a fixed offset") {
                val harness = UseCaseHarness()
                val polar = createFixture()
                harness.givenSolarTimesAvailableFor(polar)

                val times = harness.useCase(listOf(polar.location), preferences).single().successData()

                times.candleLighting shouldBe TimeState.Unavailable(preferences.candleLightingOffset)
                times.havdalah shouldBe TimeState.Unavailable(preferences.havdalahCriterion)
            }

            test("should succeed with unavailable time states for $name when havdalah is solar and the calculator finds no time") {
                val harness = UseCaseHarness()
                val polar = createFixture()
                val criterion = HalachicTimesFixtures.solarHavdalah
                val solarPreferences = HalachicTimesFixtures.preferences(havdalahCriterion = criterion)
                harness.givenSolarTimesAvailableFor(polar)
                every {
                    harness.calculator.eveningTimeForDepression(
                        criterion.depression.degrees,
                        polar.endSolar,
                        polar.location.coordinates.latitude,
                        polar.location.coordinates.longitude,
                    )
                } returns null

                val times = harness.useCase(listOf(polar.location), solarPreferences).single().successData()

                times.candleLighting shouldBe TimeState.Unavailable(solarPreferences.candleLightingOffset)
                times.havdalah shouldBe TimeState.Unavailable(criterion)
            }
        }

        test("should not let a polar location affect a regular one") {
            val harness = UseCaseHarness()
            val polar = HalachicTimesFixtures.longyearbyen()
            val brno = HalachicTimesFixtures.brno()
            harness.givenSolarTimesAvailableFor(polar, brno)

            val results = harness.useCase(listOf(polar.location, brno.location), preferences)

            val polarTimes = results[0].successData()
            val brnoTimes = results[1].successData()
            polarTimes.candleLighting.shouldBeInstanceOf<TimeState.Unavailable>()
            brnoTimes.candleLighting.shouldBeInstanceOf<TimeState.Available>()
            brnoTimes.candleLighting shouldBe brno.startSolar.resolveCandleLighting(preferences, brno.location.timeZoneId)
        }
    }
})

private fun NetworkResult<HalachicTimes>.successData(): HalachicTimes =
    shouldBeInstanceOf<NetworkResult.Success<HalachicTimes>>().data

private fun NetworkResult<HalachicTimes>.failureCause(): Throwable =
    shouldBeInstanceOf<NetworkResult.Failure>().cause.shouldNotBeNull()

private infix fun Throwable.shouldHaveInCauseChain(expected: Throwable) {
    withClue("expected $expected in the cause chain, but chain was ${causeChain()}") {
        causeChain().any { it === expected } shouldBe true
    }
}
