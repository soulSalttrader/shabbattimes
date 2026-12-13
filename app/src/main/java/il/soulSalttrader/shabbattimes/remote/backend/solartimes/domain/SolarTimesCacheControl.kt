package il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain

interface SolarTimesCacheControl {
    /**
     * Marks every cached solar time as needing a reload.
     * Old values stay as a fallback when the reload fails.
     * */
    fun invalidate()
}
