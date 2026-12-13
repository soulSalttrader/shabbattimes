package il.soulSalttrader.shabbattimes.infrastructure.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.store.InMemoryCacheStore
import il.soulSalttrader.shabbattimes.network.NetworkResult
import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

internal fun ok(label: String = "value"): NetworkResult<TestValue> = NetworkResult.Success(TestValue(label))

internal fun failed(cause: Throwable? = IllegalStateException("offline")): NetworkResult.Failure =
    NetworkResult.Failure(cause)

/** For tests that never suspend inside a load: loads run inline on the caller's thread. */
internal fun testScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

internal fun readThroughCache(
    clock: Clock = MutableClock(),
    store: CacheStore<TestValue> = InMemoryCacheStore(maxEntries = 16),
    ttl: Duration = 1.hours,
    scope: CoroutineScope = testScope(),
    onStoreError: (String, Exception) -> Unit = { _, _ -> },
) = ReadThroughCache(store, FixedTtlPolicy(ttl), clock, scope, onStoreError)
