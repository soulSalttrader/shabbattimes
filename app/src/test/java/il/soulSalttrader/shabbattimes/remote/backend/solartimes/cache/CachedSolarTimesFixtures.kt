package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.FixedTtlPolicy
import il.soulSalttrader.shabbattimes.infrastructure.cache.ReadThroughCache
import il.soulSalttrader.shabbattimes.infrastructure.cache.store.InMemoryCacheStore
import il.soulSalttrader.shabbattimes.infrastructure.cache.testScope
import il.soulSalttrader.shabbattimes.model.Coordinates
import il.soulSalttrader.shabbattimes.model.SolarTimes
import il.soulSalttrader.shabbattimes.model.SolarTimesQuery
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock
import il.soulSalttrader.shabbattimes.useCase.HalachicTimesFixtures
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CoroutineScope

internal fun buildSolarTimes(
    date: LocalDate = HalachicTimesFixtures.fridayDate,
    sunset: Instant? = Instant.parse("2026-12-04T14:52:00Z"),
    dusk: Instant? = Instant.parse("2026-12-04T15:28:00Z"),
    nauticalTwilightEnd: Instant? = Instant.parse("2026-12-04T16:05:00Z"),
    zoneOffset: ZoneOffset = ZoneOffset.ofHours(1),
) = SolarTimes(date, sunset, dusk, nauticalTwilightEnd, zoneOffset)

internal fun solarTimesQuery(
    date: LocalDate = HalachicTimesFixtures.fridayDate,
    coordinates: Coordinates = Coordinates(49.1951, 16.6068),
    timeZone: ZoneId = ZoneId.of("Europe/Prague"),
) = SolarTimesQuery(date, coordinates, timeZone)

internal fun cachedSolarTimesRepository(
    delegate: SolarTimesRepository,
    clock: Clock = MutableClock(),
    decimals: Int = 3,
    ttl: Duration = 1.hours,
    maxEntries: Int = 16,
    scope: CoroutineScope = testScope(),
) = CachedSolarTimesRepository(
    delegate = delegate,
    cache = ReadThroughCache(InMemoryCacheStore(maxEntries), FixedTtlPolicy(ttl), clock, scope),
    keyStrategy = RoundedSolarTimesCacheKeyStrategy(decimals),
)
