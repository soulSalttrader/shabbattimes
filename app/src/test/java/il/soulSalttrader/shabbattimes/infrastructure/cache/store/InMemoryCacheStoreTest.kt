package il.soulSalttrader.shabbattimes.infrastructure.cache.store

import il.soulSalttrader.shabbattimes.infrastructure.cache.T0
import il.soulSalttrader.shabbattimes.infrastructure.cache.TestValue
import il.soulSalttrader.shabbattimes.infrastructure.cache.cacheEntry
import il.soulSalttrader.shabbattimes.infrastructure.cache.testKey
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InMemoryCacheStoreTest : FunSpec({
    context("finding entries") {
        test("should return null for an unknown key") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)

            store.find(testKey("a")).shouldBeNull()
        }

        test("should return the stored entry") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("a"))

            store.find(testKey("a")) shouldBe cacheEntry("a")
        }

        test("should return an entry whose expiry has passed") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            val expired = cacheEntry("a", createdAt = T0, ttl = 1.minutes)
            store.upsert(testKey("a"), expired)

            store.find(testKey("a")) shouldBe expired
        }
    }

    context("upserting entries") {
        test("should replace the entry stored under the same key") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("old"))

            store.upsert(testKey("a"), cacheEntry("new"))

            store.find(testKey("a")) shouldBe cacheEntry("new")
        }

        test("should keep entries of different keys apart") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)

            store.upsert(testKey("a"), cacheEntry("a"))
            store.upsert(testKey("b"), cacheEntry("b"))

            store.find(testKey("a")) shouldBe cacheEntry("a")
            store.find(testKey("b")) shouldBe cacheEntry("b")
        }

        test("should not evict anything when a full store replaces an existing key") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("a"))
            store.upsert(testKey("b"), cacheEntry("b"))

            store.upsert(testKey("b"), cacheEntry("b2"))

            store.find(testKey("a")) shouldBe cacheEntry("a")
            store.find(testKey("b")) shouldBe cacheEntry("b2")
        }

        test("should keep the newer entry when an older one is written") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("newer", createdAt = T0 + 5.seconds))

            store.upsert(testKey("a"), cacheEntry("older", createdAt = T0))

            store.find(testKey("a")) shouldBe cacheEntry("newer", createdAt = T0 + 5.seconds)
        }

        test("should replace an entry with a newer one") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("older", createdAt = T0))

            store.upsert(testKey("a"), cacheEntry("newer", createdAt = T0 + 5.seconds))

            store.find(testKey("a")) shouldBe cacheEntry("newer", createdAt = T0 + 5.seconds)
        }

        test("should replace an entry written at the same instant") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("first", createdAt = T0))

            store.upsert(testKey("a"), cacheEntry("second", createdAt = T0))

            store.find(testKey("a")) shouldBe cacheEntry("second", createdAt = T0)
        }

        test("should not count a rejected write as a use") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("a", createdAt = T0 + 5.seconds))
            store.upsert(testKey("b"), cacheEntry("b"))

            store.upsert(testKey("a"), cacheEntry("older", createdAt = T0)) // rejected
            store.upsert(testKey("c"), cacheEntry("c"))

            store.find(testKey("a")).shouldBeNull() // still the least recently used
        }
    }

    context("eviction") {
        test("should evict the least recently written entry when the capacity is exceeded") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("a"))
            store.upsert(testKey("b"), cacheEntry("b"))

            store.upsert(testKey("c"), cacheEntry("c"))

            store.find(testKey("a")).shouldBeNull()
            store.find(testKey("b")) shouldBe cacheEntry("b")
            store.find(testKey("c")) shouldBe cacheEntry("c")
        }

        test("should keep an entry that was read recently") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("a"))
            store.upsert(testKey("b"), cacheEntry("b"))
            store.find(testKey("a"))

            store.upsert(testKey("c"), cacheEntry("c"))

            store.find(testKey("b")).shouldBeNull()
            store.find(testKey("a")) shouldBe cacheEntry("a")
        }

        test("should keep an entry that was replaced recently") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 2)
            store.upsert(testKey("a"), cacheEntry("a"))
            store.upsert(testKey("b"), cacheEntry("b"))
            store.upsert(testKey("a"), cacheEntry("a2"))

            store.upsert(testKey("c"), cacheEntry("c"))

            store.find(testKey("b")).shouldBeNull()
            store.find(testKey("a")) shouldBe cacheEntry("a2")
        }

        test("should keep only the most recent maxEntries entries") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 3)

            (0 until 10).forEach { store.upsert(testKey("k$it"), cacheEntry("v$it")) }

            (0 until 7).forEach { store.find(testKey("k$it")).shouldBeNull() }
            (7 until 10).forEach { store.find(testKey("k$it")) shouldBe cacheEntry("v$it") }
        }
    }

    context("construction") {
        listOf(0, -1).forEach { invalid ->
            test("should reject a capacity of $invalid") {
                shouldThrow<IllegalArgumentException> { InMemoryCacheStore<TestValue>(maxEntries = invalid) }
            }
        }
    }

    context("concurrent access") {
        test("should keep every entry when many coroutines write at once") {
            val store = InMemoryCacheStore<TestValue>(maxEntries = 1_000)

            withContext(Dispatchers.Default) {
                (0 until 500).map { launch { store.upsert(testKey("k$it"), cacheEntry("v$it")) } }.joinAll()
            }

            (0 until 500).forEach { store.find(testKey("k$it")) shouldBe cacheEntry("v$it") }
        }
    }
})
