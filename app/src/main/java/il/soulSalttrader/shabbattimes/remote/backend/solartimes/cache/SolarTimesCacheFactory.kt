package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheErrorReporter
import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheStore
import il.soulSalttrader.shabbattimes.infrastructure.cache.FixedTtlPolicy
import il.soulSalttrader.shabbattimes.infrastructure.cache.ReadThroughCache
import il.soulSalttrader.shabbattimes.infrastructure.cache.store.InMemoryCacheStore
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope

internal const val SOLAR_TIMES_CACHE_NAME = "solartimes"

internal fun createCachedSolarTimesRepository(
    delegate: SolarTimesRepository,
    config: SolarTimesCacheConfig,
    clock: Clock,
    scope: CoroutineScope,
    errorReporter: CacheErrorReporter,
    store: CacheStore<SolarTimes> = InMemoryCacheStore(config.maxEntries),
): CachedSolarTimesRepository = CachedSolarTimesRepository(
    delegate = delegate,
    cache = ReadThroughCache(
        store = store,
        ttlPolicy = FixedTtlPolicy(config.ttl),
        clock = clock,
        scope = scope,
        onStoreError = { operation, cause -> errorReporter.report(SOLAR_TIMES_CACHE_NAME, operation, cause) },
    ),
    keyStrategy = RoundedSolarTimesCacheKeyStrategy(config.keyPrecisionDecimals),
)
