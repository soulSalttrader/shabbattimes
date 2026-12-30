package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.failed
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.Loaded
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.fresh
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.lookup.stale
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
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

            repository.lookUp(solarTimesQuery())
            repository.lookUp(solarTimesQuery())

            delegate.callCount shouldBe 1
        }

        test("should return the delegate's data both times") {
            val data = buildSolarTimes(sunset = Instant.parse("2026-12-04T14:50:00Z"))
            val repository = cachedSolarTimesRepository(RecordingSolarTimesRepository(NetworkResult.Success(data)))

            repository.lookUp(solarTimesQuery()) shouldBe fresh(data)
            repository.lookUp(solarTimesQuery()) shouldBe fresh(data)
        }

        test("should share an entry between coordinates in the same cell") {
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, decimals = 3)

            repository.lookUp(solarTimesQuery(coordinates = Coordinates(49.1951, 16.6068)))
            repository.lookUp(solarTimesQuery(coordinates = Coordinates(49.1949, 16.6071)))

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

                repository.lookUp(solarTimesQuery())
                repository.lookUp(other)

                delegate.callCount shouldBe 2
            }
        }
    }

    context("the delegate query") {
        test("should carry the cell center instead of the requested coordinates") {
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, decimals = 3)

            repository.lookUp(solarTimesQuery(coordinates = Coordinates(49.1951, 16.6068)))

            delegate.queries.single() shouldBe solarTimesQuery(coordinates = Coordinates(49.195, 16.607))
        }
    }

    context("failures") {
        test("should return the failure when nothing is cached") {
            val cause = IllegalStateException("offline")
            val repository = cachedSolarTimesRepository(RecordingSolarTimesRepository(failed(cause)))

            repository.lookUp(solarTimesQuery()) shouldBe NetworkResult.Failure(cause)
        }

        test("should not cache a failure") {
            val data = buildSolarTimes()
            val delegate = RecordingSolarTimesRepository(failed(), NetworkResult.Success(data))
            val repository = cachedSolarTimesRepository(delegate)

            repository.lookUp(solarTimesQuery()).shouldBeInstanceOf<NetworkResult.Failure>()

            repository.lookUp(solarTimesQuery()) shouldBe fresh(data)
            delegate.callCount shouldBe 2
        }
    }

    context("expiry") {
        test("should call the delegate again once the entry has expired") {
            val clock = MutableClock()
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, clock, ttl = 1.hours)
            repository.lookUp(solarTimesQuery())

            clock.advance(1.hours)
            repository.lookUp(solarTimesQuery())

            delegate.callCount shouldBe 2
        }
    }

    context("freshness") {
        test("should report data loaded from the delegate as fresh") {
            val data = buildSolarTimes()
            val repository = cachedSolarTimesRepository(RecordingSolarTimesRepository(NetworkResult.Success(data)))

            repository.lookUp(solarTimesQuery()) shouldBe fresh(data)
        }

        test("should report data served from the cache as fresh") {
            val data = buildSolarTimes()
            val repository = cachedSolarTimesRepository(RecordingSolarTimesRepository(NetworkResult.Success(data)))
            repository.lookUp(solarTimesQuery())

            repository.lookUp(solarTimesQuery()) shouldBe fresh(data)
        }

        test("should report expired data as stale, with the cause, when the reload fails") {
            val clock = MutableClock()
            val data = buildSolarTimes()
            val cause = IllegalStateException("offline")
            val repository = cachedSolarTimesRepository(
                RecordingSolarTimesRepository(NetworkResult.Success(data), failed(cause)),
                clock,
                ttl = 1.hours,
            )
            repository.lookUp(solarTimesQuery())
            clock.advance(2.hours)

            repository.lookUp(solarTimesQuery()) shouldBe stale(data, cause)
        }

        test("should report the old data as stale when the reload after invalidate fails") {
            val clock = MutableClock()
            val data = buildSolarTimes()
            val cause = IllegalStateException("offline")
            val repository = cachedSolarTimesRepository(
                RecordingSolarTimesRepository(NetworkResult.Success(data), failed(cause)),
                clock,
            )
            repository.lookUp(solarTimesQuery())
            clock.advance(1.seconds)

            repository.invalidate()

            repository.lookUp(solarTimesQuery()) shouldBe stale(data, cause)
        }

        test("should report fresh data again once a reload succeeds") {
            val clock = MutableClock()
            val old = buildSolarTimes()
            val reloaded = buildSolarTimes(sunset = Instant.parse("2026-12-04T14:50:00Z"))
            val repository = cachedSolarTimesRepository(
                RecordingSolarTimesRepository(NetworkResult.Success(old), failed(), NetworkResult.Success(reloaded)),
                clock,
                ttl = 1.hours,
            )
            repository.lookUp(solarTimesQuery())
            clock.advance(2.hours)
            repository.lookUp(solarTimesQuery()).shouldBeInstanceOf<NetworkResult.Success<Loaded<SolarTimes>>>()

            repository.lookUp(solarTimesQuery()) shouldBe fresh(reloaded)
        }
    }

    context("invalidation") {
        test("should call the delegate again after invalidate") {
            val clock = MutableClock()
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, clock)
            repository.lookUp(solarTimesQuery())
            clock.advance(1.seconds)

            repository.invalidate()
            repository.lookUp(solarTimesQuery())

            delegate.callCount shouldBe 2
        }
    }

    context("capacity") {
        test("should evict an entry beyond maxEntries") {
            val delegate = RecordingSolarTimesRepository()
            val repository = cachedSolarTimesRepository(delegate, maxEntries = 1)
            val brno = solarTimesQuery()
            val jerusalem = solarTimesQuery(coordinates = Coordinates(31.7683, 35.2137))

            repository.lookUp(brno)
            repository.lookUp(jerusalem)
            repository.lookUp(brno)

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
                cachedSolarTimesRepository(delegate).lookUp(solarTimesQuery())
            }
        }
    }
})
