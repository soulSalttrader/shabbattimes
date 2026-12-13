package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheErrorReporter
import il.soulSalttrader.shabbattimes.repository.SolarTimesRepository
import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock

/**
 * The real cache stack over [delegate], for the `decorate` parameter of `vmTest`.
 * Everything below it is counted.
 * */
internal fun withSolarTimesCache(delegate: SolarTimesRepository): SolarTimesRepository =
    createCachedSolarTimesRepository(
        delegate = delegate,
        config = SolarTimesCacheConfig(),
        clock = MutableClock(),
        errorReporter = CacheErrorReporter.None,
    )
