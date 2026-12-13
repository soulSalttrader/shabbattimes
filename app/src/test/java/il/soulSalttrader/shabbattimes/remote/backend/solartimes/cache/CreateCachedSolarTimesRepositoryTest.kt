package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheErrorReporter
import il.soulSalttrader.shabbattimes.infrastructure.cache.RecordingCacheErrorReporter
import il.soulSalttrader.shabbattimes.infrastructure.cache.store.ThrowingCacheStore
import il.soulSalttrader.shabbattimes.infrastructure.cache.testScope
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.hours

class CreateCachedSolarTimesRepositoryTest : FunSpec({
    val brno = Coordinates(49.1951, 16.6068)
    val thousandthsApart = Coordinates(49.1961, 16.6068) // same cell at 2 decimals, another at 3

    context("configuration") {
        mapOf(2 to 1, 3 to 2).forEach { (decimals, expectedCalls) ->
            test("should use the configured key precision of $decimals decimals") {
                val delegate = RecordingSolarTimesRepository()
                val repository = createCachedSolarTimesRepository(
                    delegate = delegate,
                    config = SolarTimesCacheConfig(keyPrecisionDecimals = decimals),
                    clock = MutableClock(),
                    errorReporter = CacheErrorReporter.None,
                    scope = testScope(),
                )

                repository.getSolarTimes(solarTimesQuery(coordinates = brno))
                repository.getSolarTimes(solarTimesQuery(coordinates = thousandthsApart))

                delegate.callCount shouldBe expectedCalls
            }
        }

        test("should use the configured time to live") {
            val clock = MutableClock()
            val delegate = RecordingSolarTimesRepository()
            val repository = createCachedSolarTimesRepository(
                delegate = delegate,
                config = SolarTimesCacheConfig(ttl = 1.hours),
                clock = clock,
                errorReporter = CacheErrorReporter.None,
                scope = testScope(),
            )
            repository.getSolarTimes(solarTimesQuery())

            clock.advance(1.hours)
            repository.getSolarTimes(solarTimesQuery())

            delegate.callCount shouldBe 2
        }

        test("should use the configured capacity") {
            val delegate = RecordingSolarTimesRepository()
            val repository = createCachedSolarTimesRepository(
                delegate = delegate,
                config = SolarTimesCacheConfig(maxEntries = 1),
                clock = MutableClock(),
                errorReporter = CacheErrorReporter.None,
                scope = testScope(),
            )
            val jerusalem = solarTimesQuery(coordinates = Coordinates(31.7683, 35.2137))

            repository.getSolarTimes(solarTimesQuery())
            repository.getSolarTimes(jerusalem)
            repository.getSolarTimes(solarTimesQuery())

            delegate.callCount shouldBe 3
        }
    }

    context("store errors") {
        test("should report a failing store with the cache name and the failed operation") {
            val cause = IllegalStateException("db down")
            val store = ThrowingCacheStore<SolarTimes>().apply { findFailure = cause }
            val reporter = RecordingCacheErrorReporter()
            val repository = createCachedSolarTimesRepository(
                delegate = RecordingSolarTimesRepository(),
                config = SolarTimesCacheConfig(),
                clock = MutableClock(),
                errorReporter = reporter,
                scope = testScope(),
                store = store,
            )

            repository.getSolarTimes(solarTimesQuery())

            reporter.reports shouldBe listOf(RecordingCacheErrorReporter.Report("solartimes", "find", cause))
        }

        test("should still return the data when the store fails") {
            val data = buildSolarTimes()
            val store = ThrowingCacheStore<SolarTimes>().apply {
                findFailure = IllegalStateException("db down")
                upsertFailure = IllegalStateException("db full")
            }
            val repository = createCachedSolarTimesRepository(
                delegate = RecordingSolarTimesRepository(NetworkResult.Success(data)),
                config = SolarTimesCacheConfig(),
                clock = MutableClock(),
                errorReporter = CacheErrorReporter.None,
                scope = testScope(),
                store = store,
            )

            repository.getSolarTimes(solarTimesQuery()) shouldBe NetworkResult.Success(data)
        }

        test("should report nothing when the store works") {
            val reporter = RecordingCacheErrorReporter()
            val repository = createCachedSolarTimesRepository(
                delegate = RecordingSolarTimesRepository(),
                config = SolarTimesCacheConfig(),
                clock = MutableClock(),
                errorReporter = reporter,
                scope = testScope(),
            )

            repository.getSolarTimes(solarTimesQuery())

            reporter.reports.shouldBeEmpty()
        }
    }
})
