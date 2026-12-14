package il.soulSalttrader.shabbattimes.useCase

import il.soulSalttrader.shabbattimes.model.HalachicTimes
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Freshness
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Loaded
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.StubLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.fresh
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.stale
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class GetHalachicTimesUseCaseFreshnessTest : FunSpec({
    val brno = HalachicTimesFixtures.brno()
    val jerusalem = HalachicTimesFixtures.jerusalem()
    val offline = IllegalStateException("offline")
    val timedOut = IllegalStateException("timeout")

    fun lookupFor(
        fixture: HalachicTimesFixtures.LocationFixture,
        start: NetworkResult<Loaded<SolarTimes>> = fresh(fixture.startSolar),
        end: NetworkResult<Loaded<SolarTimes>> = fresh(fixture.endSolar),
    ) = arrayOf(fixture.startQuery to start, fixture.endQuery to end)

    context("a single location") {
        test("should be fresh when both days are fresh") {
            val useCase = useCaseOver(StubLookup(*lookupFor(brno)))

            useCase.halachicTimesOf(brno.location).freshness shouldBe Freshness.Fresh
        }

        test("should be stale when the start day is stale") {
            val lookup = StubLookup(*lookupFor(brno, start = stale(brno.startSolar, offline)))

            useCaseOver(lookup).halachicTimesOf(brno.location).freshness shouldBe Freshness.Stale(offline)
        }

        test("should be stale when the end day is stale") {
            val lookup = StubLookup(*lookupFor(brno, end = stale(brno.endSolar, offline)))

            useCaseOver(lookup).halachicTimesOf(brno.location).freshness shouldBe Freshness.Stale(offline)
        }

        test("should keep the start day's cause when both days are stale") {
            val lookup = StubLookup(
                *lookupFor(
                    brno,
                    start = stale(brno.startSolar, offline),
                    end = stale(brno.endSolar, timedOut),
                ),
            )

            useCaseOver(lookup).halachicTimesOf(brno.location).freshness shouldBe Freshness.Stale(offline)
        }
    }

    context("times computed from stale data") {
        test("should be the same as the times computed from fresh data") {
            val fromFresh = useCaseOver(StubLookup(*lookupFor(brno))).halachicTimesOf(brno.location)
            val fromStale = useCaseOver(
                StubLookup(
                    *lookupFor(
                        brno,
                        start = stale(brno.startSolar, offline),
                        end = stale(brno.endSolar, offline),
                    ),
                ),
            ).halachicTimesOf(brno.location)

            fromStale.candleLighting shouldBe fromFresh.candleLighting
            fromStale.havdalah shouldBe fromFresh.havdalah
        }
    }

    context("failures") {
        test("should fail when a day cannot be loaded, even if the other is stale") {
            val lookup = StubLookup(
                *lookupFor(
                    brno,
                    start = stale(brno.startSolar, offline),
                    end = NetworkResult.Failure(timedOut),
                ),
            )

            useCaseOver(lookup)(listOf(brno.location), HalachicTimesFixtures.preferences()) shouldBe
                listOf(NetworkResult.Failure(timedOut))
        }
    }

    context("several locations") {
        test("should report the freshness of each location on its own") {
            val lookup = StubLookup(
                *lookupFor(brno, start = stale(brno.startSolar, offline)),
                *lookupFor(jerusalem),
            )

            val results = useCaseOver(lookup)(
                listOf(brno.location, jerusalem.location),
                HalachicTimesFixtures.preferences(),
            )

            results.map { it.shouldBeInstanceOf<NetworkResult.Success<HalachicTimes>>().data.freshness } shouldBe
                listOf(Freshness.Stale(offline), Freshness.Fresh)
        }
    }
})
