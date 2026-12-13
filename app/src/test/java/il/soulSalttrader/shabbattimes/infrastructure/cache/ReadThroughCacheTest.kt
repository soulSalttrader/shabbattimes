package il.soulSalttrader.shabbattimes.infrastructure.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.store.InMemoryCacheStore
import il.soulSalttrader.shabbattimes.infrastructure.cache.store.ThrowingCacheStore
import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ReadThroughCacheTest : FunSpec({
    context("a miss") {
        test("should load, store and return the value") {
            val clock = MutableClock()
            val store = InMemoryCacheStore<TestValue>(maxEntries = 4)
            val cache = readThroughCache(clock, store, ttl = 1.hours)
            val loader = ScriptedLoader(ok("a"))

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("a"))

            loader.callCount shouldBe 1
            store.find(testKey()) shouldBe CacheEntry(TestValue("a"), createdAt = T0, expiresAt = T0 + 1.hours)
        }

        test("should stamp the entry with the time the request started, not the time it finished") {
            val clock = MutableClock()
            val store = InMemoryCacheStore<TestValue>(maxEntries = 4)
            val cache = readThroughCache(clock, store, ttl = 1.hours)

            cache.getOrLoad(testKey()) {
                clock.advance(5.seconds)
                ok("a")
            }

            store.find(testKey()) shouldBe CacheEntry(TestValue("a"), createdAt = T0, expiresAt = T0 + 1.hours)
        }

        test("should keep the values of different keys apart") {
            val cache = readThroughCache()
            val loader = ScriptedLoader(ok("a"), ok("b"))

            cache.getOrLoad(testKey("a"), loader.load) shouldBe CacheResult.Fresh(TestValue("a"))
            cache.getOrLoad(testKey("b"), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))

            loader.callCount shouldBe 2
        }
    }

    context("a hit") {
        test("should serve a fresh entry without calling the loader") {
            val cache = readThroughCache()
            val loader = ScriptedLoader(ok("a"), ok("never used"))
            cache.getOrLoad(testKey(), loader.load)

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("a"))

            loader.callCount shouldBe 1
        }
    }

    context("expiry") {
        test("should serve an entry one moment before its expiry") {
            val clock = MutableClock()
            val cache = readThroughCache(clock, ttl = 1.hours)
            val loader = ScriptedLoader(ok("a"), ok("b"))
            cache.getOrLoad(testKey(), loader.load)

            clock.advance(1.hours - 1.milliseconds)

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("a"))
            loader.callCount shouldBe 1
        }

        test("should reload an entry exactly at its expiry") {
            val clock = MutableClock()
            val cache = readThroughCache(clock, ttl = 1.hours)
            val loader = ScriptedLoader(ok("a"), ok("b"))
            cache.getOrLoad(testKey(), loader.load)

            clock.advance(1.hours)

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
            loader.callCount shouldBe 2
        }

        test("should serve the reloaded value until it expires in turn") {
            val clock = MutableClock()
            val cache = readThroughCache(clock, ttl = 1.hours)
            val loader = ScriptedLoader(ok("a"), ok("b"), ok("never used"))
            cache.getOrLoad(testKey(), loader.load)
            clock.advance(1.hours)
            cache.getOrLoad(testKey(), loader.load)

            clock.advance(30.minutes)

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
            loader.callCount shouldBe 2
        }
    }

    context("failed loads") {
        test("should report the failure when nothing is cached") {
            val cause = IllegalStateException("offline")
            val cache = readThroughCache()
            val loader = ScriptedLoader(failed(cause))

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Failed(cause)
        }

        test("should not store a failure") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 4)
            val cache = readThroughCache(store = store)
            val loader = ScriptedLoader(failed(), ok("a"))

            cache.getOrLoad(testKey(), loader.load)

            store.find(testKey()).shouldBeNull()
            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("a"))
            loader.callCount shouldBe 2
        }

        test("should serve the expired entry as stale when the reload fails") {
            val clock = MutableClock()
            val cause = IllegalStateException("offline")
            val cache = readThroughCache(clock, ttl = 1.hours)
            val loader = ScriptedLoader(ok("a"), failed(cause))
            cache.getOrLoad(testKey(), loader.load)
            clock.advance(2.hours)

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Stale(TestValue("a"), cause)
        }

        test("should keep the old entry when the reload fails") {
            val clock = MutableClock()
            val store = InMemoryCacheStore<TestValue>(maxEntries = 4)
            val cache = readThroughCache(clock, store, ttl = 1.hours)
            val loader = ScriptedLoader(ok("a"), failed())
            cache.getOrLoad(testKey(), loader.load)
            clock.advance(2.hours)

            cache.getOrLoad(testKey(), loader.load)

            store.find(testKey()) shouldBe CacheEntry(TestValue("a"), createdAt = T0, expiresAt = T0 + 1.hours)
        }

        test("should retry on every call while the entry stays expired, and recover when the load succeeds") {
            val clock = MutableClock()
            val cache = readThroughCache(clock, ttl = 1.hours)
            val loader = ScriptedLoader(ok("a"), failed(), failed(), ok("b"))
            cache.getOrLoad(testKey(), loader.load)
            clock.advance(2.hours)

            cache.getOrLoad(testKey(), loader.load).shouldBeInstanceOf<CacheResult.Stale<TestValue>>()
            cache.getOrLoad(testKey(), loader.load).shouldBeInstanceOf<CacheResult.Stale<TestValue>>()
            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
            loader.callCount shouldBe 4
        }

        test("should propagate an exception thrown by the loader and store nothing") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 4)
            val cache = readThroughCache(store = store)

            shouldThrow<IllegalStateException> { cache.getOrLoad(testKey()) { throw IllegalStateException("bug") } }

            store.find(testKey()).shouldBeNull()
        }
    }

    context("invalidation") {
        test("should reload a fresh entry after invalidate") {
            val clock = MutableClock()
            val cache = readThroughCache(clock)
            val loader = ScriptedLoader(ok("a"), ok("b"))
            cache.getOrLoad(testKey(), loader.load)
            clock.advance(1.seconds)

            cache.invalidate()

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
            loader.callCount shouldBe 2
        }

        test("should reload every key after invalidate") {
            val clock = MutableClock()
            val cache = readThroughCache(clock)
            val loader = ScriptedLoader(ok("a"), ok("b"), ok("a2"), ok("b2"))
            cache.getOrLoad(testKey("a"), loader.load)
            cache.getOrLoad(testKey("b"), loader.load)
            clock.advance(1.seconds)

            cache.invalidate()

            cache.getOrLoad(testKey("a"), loader.load) shouldBe CacheResult.Fresh(TestValue("a2"))
            cache.getOrLoad(testKey("b"), loader.load) shouldBe CacheResult.Fresh(TestValue("b2"))
        }

        test("should serve the old value as stale when the reload after an invalidate fails") {
            val clock = MutableClock()
            val cause = IllegalStateException("offline")
            val cache = readThroughCache(clock)
            val loader = ScriptedLoader(ok("a"), failed(cause))
            cache.getOrLoad(testKey(), loader.load)
            clock.advance(1.seconds)

            cache.invalidate()

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Stale(TestValue("a"), cause)
        }

        test("should serve the refreshed entry without another load") {
            val clock = MutableClock()
            val cache = readThroughCache(clock)
            val loader = ScriptedLoader(ok("a"), ok("b"), ok("never used"))
            cache.getOrLoad(testKey(), loader.load)
            clock.advance(1.seconds)
            cache.invalidate()
            clock.advance(1.seconds)
            cache.getOrLoad(testKey(), loader.load)

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
            loader.callCount shouldBe 2
        }

        test("should treat an entry created at the same instant as an invalidation as invalidated") {
            val cache = readThroughCache(MutableClock())
            val loader = ScriptedLoader(ok("a"), ok("b"))
            cache.getOrLoad(testKey(), loader.load)

            cache.invalidate() // the clock has not moved

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
        }

        test("should keep fresh a reload that started at the very instant of an invalidation") {
            val cache = readThroughCache(MutableClock()) // the clock never moves
            val loader = ScriptedLoader(ok("a"), ok("b"), ok("never used"))
            cache.getOrLoad(testKey(), loader.load)
            cache.invalidate()
            cache.getOrLoad(testKey(), loader.load) // reloads in the same tick

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
            loader.callCount shouldBe 2
        }

        test("should not treat a load that started before an invalidation as fresh") {
            runTest {
                val clock = MutableClock()
                val cache = readThroughCache(clock)
                val gated = GatedLoader(ok("old"))
                val inFlight = async { cache.getOrLoad(testKey(), gated.load) }
                runCurrent()
                clock.advance(1.seconds)
                cache.invalidate()
                gated.release()

                inFlight.await() shouldBe CacheResult.Fresh(TestValue("old")) // its own caller still gets the value

                val loader = ScriptedLoader(ok("new"))
                cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("new"))
                loader.callCount shouldBe 1
            }
        }

        listOf(Duration.ZERO, 1.seconds).forEach { gap ->
            test("should not store a load that started $gap before an invalidation") {
                runTest {
                    val clock = MutableClock()
                    val store = InMemoryCacheStore<TestValue>(maxEntries = 4)
                    val cache = readThroughCache(clock, store, scope = backgroundScope)
                    val gated = GatedLoader(ok("old"))
                    val inFlight = async { cache.getOrLoad(testKey(), gated.load) }
                    runCurrent()
                    clock.advance(gap)

                    cache.invalidate()
                    gated.release()

                    inFlight.await() shouldBe CacheResult.Fresh(TestValue("old")) // its own caller still gets the value
                    store.find(testKey()).shouldBeNull()
                }
            }
        }
    }

    context("store failures") {
        test("should treat a failing find as a miss") {
            val store = ThrowingCacheStore<TestValue>().apply { findFailure = IllegalStateException("db down") }
            val cache = readThroughCache(store = store)
            val loader = ScriptedLoader(ok("a"))

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("a"))
        }

        test("should still return the loaded value when the upsert fails") {
            val store = ThrowingCacheStore<TestValue>().apply { upsertFailure = IllegalStateException("db full") }
            val cache = readThroughCache(store = store)
            val loader = ScriptedLoader(ok("a"))

            cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("a"))
        }

        test("should report each store error with the failed operation") {
            val reported = mutableListOf<String>()
            val store = ThrowingCacheStore<TestValue>().apply {
                findFailure = IllegalStateException("db down")
                upsertFailure = IllegalStateException("db full")
            }
            val cache = readThroughCache(store = store, onStoreError = { operation, _ -> reported += operation })

            cache.getOrLoad(testKey(), ScriptedLoader(ok("a")).load)

            reported shouldBe listOf("find", "upsert")
        }

        test("should rethrow cancellation from find") {
            val store = ThrowingCacheStore<TestValue>().apply { findFailure = CancellationException("cancelled") }
            val cache = readThroughCache(store = store)

            shouldThrow<CancellationException> { cache.getOrLoad(testKey(), ScriptedLoader(ok("a")).load) }
        }

        test("should rethrow cancellation from upsert") {
            val store = ThrowingCacheStore<TestValue>().apply { upsertFailure = CancellationException("cancelled") }
            val cache = readThroughCache(store = store)

            shouldThrow<CancellationException> { cache.getOrLoad(testKey(), ScriptedLoader(ok("a")).load) }
        }

        test("should still serve the value when the error callback throws on a failing find") {
            val store = ThrowingCacheStore<TestValue>().apply { findFailure = IllegalStateException("db down") }
            val cache = readThroughCache(store = store, onStoreError = { _, _ -> throw IllegalStateException("reporter bug") })

            cache.getOrLoad(testKey(), ScriptedLoader(ok("a")).load) shouldBe CacheResult.Fresh(TestValue("a"))
        }

        test("should still serve the value when the error callback throws on a failing upsert") {
            val store = ThrowingCacheStore<TestValue>().apply { upsertFailure = IllegalStateException("db full") }
            val cache = readThroughCache(store = store, onStoreError = { _, _ -> throw IllegalStateException("reporter bug") })

            cache.getOrLoad(testKey(), ScriptedLoader(ok("a")).load) shouldBe CacheResult.Fresh(TestValue("a"))
        }
    }

    context("cancellation") {
        test("should propagate a cancellation during the load and store nothing") {
            runTest {
                val store = InMemoryCacheStore<TestValue>(maxEntries = 4)
                val cache = readThroughCache(store = store)
                val gated = GatedLoader(ok("a"))
                val inFlight = async { cache.getOrLoad(testKey(), gated.load) }
                runCurrent()

                inFlight.cancel()

                shouldThrow<CancellationException> { inFlight.await() }
                store.find(testKey()).shouldBeNull()
            }
        }

        test("should load again after the load of a cancelled caller failed") {
            runTest {
                val cache = readThroughCache(scope = backgroundScope)
                val gated = GatedLoader(failed())
                val inFlight = async { cache.getOrLoad(testKey(), gated.load) }
                runCurrent()
                inFlight.cancel()
                gated.release()
                runCurrent() // the flight finishes with a failure, stores nothing and removes itself
                val loader = ScriptedLoader(ok("b"))

                cache.getOrLoad(testKey(), loader.load) shouldBe CacheResult.Fresh(TestValue("b"))
                loader.callCount shouldBe 1
            }
        }
    }

    context("racing writes") {
        test("should not let a slower older write replace a newer entry") {
            val store = InterceptingCacheStore<TestValue>()
            val cache = readThroughCache(MutableClock(), store)
            // while this load's write is on its way, a newer load stored its entry
            store.beforeUpsert = { key, _ ->
                store.delegate.upsert(key, cacheEntry("newer", createdAt = T0 + 5.seconds))
            }

            cache.getOrLoad(testKey(), ScriptedLoader(ok("older")).load)

            store.delegate.find(testKey())?.value shouldBe TestValue("newer")
        }
    }
})
