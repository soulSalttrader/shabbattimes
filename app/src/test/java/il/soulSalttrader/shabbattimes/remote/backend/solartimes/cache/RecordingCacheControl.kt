package il.soulSalttrader.shabbattimes.remote.backend.solartimes.cache

import il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain.SolarTimesCacheControl

/**
 * Counts invalidations.
 * Forwards them when the stack under test has a real cache.
 * */
internal class RecordingCacheControl(
    private val forwardTo: SolarTimesCacheControl? = null,
) : SolarTimesCacheControl {
    var invalidations = 0
        private set

    override fun invalidate() {
        invalidations++
        forwardTo?.invalidate()
    }
}
