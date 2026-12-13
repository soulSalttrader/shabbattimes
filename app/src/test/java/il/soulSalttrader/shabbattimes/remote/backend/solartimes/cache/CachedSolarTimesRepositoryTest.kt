package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.failed
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository
import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.time.Instant
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

class CachedSolarTimesRepositoryTest : FunSpec({
    context("a repeated request") {
        test("should serve the second identical request without calling the delegate") {
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate)

            repository.getSolarTimes(solarTimesQuery())
            repository.getSolarTimes(solarTimesQuery())

            delegate.callCount shouldBe 1
        }

        test("should return the delegate's data both times") {
            val data = buildSolarTimes(sunset = Instant.parse("2026-12-04T14:50:00Z"))
            val repository = cachedSolarTimesRepository(RecordingSolarTimesRepository(NetworkResult.Success(data)))

            repository.getSolarTimes(solarTimesQuery()) shouldBe NetworkResult.Success(data)
            repository.getSolarTimes(solarTimesQuery()) shouldBe NetworkResult.Success(data)
        }

        test("should share an entry between coordinates in the same cell") {
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, decimals = 3)

            repository.getSolarTimes(solarTimesQuery(coordinates = Coordinates(49.1951, 16.6068)))
            repository.getSolarTimes(solarTimesQuery(coordinates = Coordinates(49.1949, 16.6071)))

            delegate.callCount shouldBe 1
        }
    }

    context("requests that differ in the key") {
        mapOf(
            "date" to solarTimesQuery(date = HalachicTimesFixtures.saturdayDate),
            "time zone" to solarTimesQuery(timeZone = ZoneId.of("Europe/Berlin")),
            "cell" to solarTimesQuery(coordinates = Coordinates(49.1961, 16.6068)),
        ).forEach { (what, other) ->
            test("should call the delegate again for another $what") {
                val delegate = RecordingSolarTimesRepository()
                val repository = cachedSolarTimesRepository(delegate)

                repository.getSolarTimes(solarTimesQuery())
                repository.getSolarTimes(other)

                delegate.callCount shouldBe 2
            }
        }
    }

    context("the delegate query") {
        test("should carry the cell center instead of the requested coordinates") {
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, decimals = 3)

            repository.getSolarTimes(solarTimesQuery(coordinates = Coordinates(49.1951, 16.6068)))

            delegate.queries.single() shouldBe solarTimesQuery(coordinates = Coordinates(49.195, 16.607))
        }
    }

    context("failures") {
        test("should return the failure when nothing is cached") {
            val cause = IllegalStateException("offline")
            val repository = cachedSolarTimesRepository(RecordingSolarTimesRepository(failed(cause)))

            repository.getSolarTimes(solarTimesQuery()) shouldBe NetworkResult.Failure(cause)
        }

        test("should not cache a failure") {
            val data = buildSolarTimes()
            val delegate = RecordingSolarTimesRepository(failed(), NetworkResult.Success(data))
            val repository = cachedSolarTimesRepository(delegate)

            repository.getSolarTimes(solarTimesQuery()).shouldBeInstanceOf<NetworkResult.Failure>()

            repository.getSolarTimes(solarTimesQuery()) shouldBe NetworkResult.Success(data)
            delegate.callCount shouldBe 2
        }
    }

    context("expiry") {
        test("should call the delegate again once the entry has expired") {
            val clock = MutableClock()
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, clock, ttl = 1.hours)
            repository.getSolarTimes(solarTimesQuery())

            clock.advance(1.hours)
            repository.getSolarTimes(solarTimesQuery())

            delegate.callCount shouldBe 2
        }

        test("should serve the expired data when the reload fails") {
            val clock = MutableClock()
            val data = buildSolarTimes()
            val repository = cachedSolarTimesRepository(
                RecordingSolarTimesRepository(NetworkResult.Success(data), failed()),
                clock,
                ttl = 1.hours,
            )
            repository.getSolarTimes(solarTimesQuery())
            clock.advance(2.hours)

            repository.getSolarTimes(solarTimesQuery()) shouldBe NetworkResult.Success(data)
        }
    }

    context("invalidation") {
        test("should call the delegate again after invalidate") {
            val clock = MutableClock()
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, clock)
            repository.getSolarTimes(solarTimesQuery())
            clock.advance(1.seconds)

            repository.invalidate()
            repository.getSolarTimes(solarTimesQuery())

            delegate.callCount shouldBe 2
        }

        test("should serve the old data when the reload after invalidate fails") {
            val clock = MutableClock()
            val data = buildSolarTimes()
            val repository = cachedSolarTimesRepository(
                RecordingSolarTimesRepository(NetworkResult.Success(data), failed()),
                clock,
            )
            repository.getSolarTimes(solarTimesQuery())
            clock.advance(1.seconds)

            repository.invalidate()

            repository.getSolarTimes(solarTimesQuery()) shouldBe NetworkResult.Success(data)
        }
    }

    context("capacity") {
        test("should evict an entry beyond maxEntries") {
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, maxEntries = 1)
            val brno = solarTimesQuery()
            val jerusalem = solarTimesQuery(coordinates = Coordinates(31.7683, 35.2137))

            repository.getSolarTimes(brno)
            repository.getSolarTimes(jerusalem)
            repository.getSolarTimes(brno)

            delegate.callCount shouldBe 3
        }
    }

    context("cancellation") {
        test("should let a cancellation from the delegate propagate") {
            val delegate = object : SolarTimesRepository {
                override suspend fun getSolarTimes(query: SolarTimesQuery): NetworkResult<SolarTimes> =
                    throw CancellationException("cancelled")
            }

            shouldThrow<CancellationException> {
                cachedSolarTimesRepository(delegate).getSolarTimes(solarTimesQuery())
            }
        }
    }
})
