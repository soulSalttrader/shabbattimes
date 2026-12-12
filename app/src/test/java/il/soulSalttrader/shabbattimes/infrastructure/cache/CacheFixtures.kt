package il.soulSalttrader.shabbattimes.infrastructure.cache

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

internal val T0: Instant = Instant.parse("2026-12-04T10:00:00Z")
internal data class TestValue(val label: String)
internal data class TestKey(override val value: String) : CacheKey
internal fun testKey(value: String = "key") = TestKey(value)

internal fun cacheEntry(
    label: String = "value",
    createdAt: Instant = T0,
    ttl: Duration = 1.hours,
) = CacheEntry(TestValue(label), createdAt, createdAt + ttl)
