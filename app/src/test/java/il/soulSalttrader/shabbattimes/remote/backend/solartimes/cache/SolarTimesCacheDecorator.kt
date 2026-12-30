package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.infrastructure.cache.CacheErrorReporter
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesLookup
import il.soulSalttrader.shabbattimes.remote.backend.solartimes.SolarTimesRepository
import il.soulSalttrader.shabbattimes.ui.viewModel.MutableClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * The real cache stack over [delegate], for the `decorate` parameter of `vmTest`.
 * Everything below it is counted.
 * */
internal fun withSolarTimesCache(delegate: SolarTimesRepository): SolarTimesLookup =
    createCachedSolarTimesRepository(
        delegate = delegate,
        config = SolarTimesCacheConfig(),
        clock = MutableClock(),
        // vmTest points Dispatchers.Main at the test scheduler before it builds the fixture, so loads use virtual time
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
        errorReporter = CacheErrorReporter.None,
    )
