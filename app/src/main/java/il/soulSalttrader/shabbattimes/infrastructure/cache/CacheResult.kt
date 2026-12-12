package il.soulSalttrader.shabbattimes.infrastructure.cache

sealed interface CacheResult<out V> {
    /** A valid value: from a fresh entry, or just loaded (and stored). */
    data class Fresh<out V>(val value: V) : CacheResult<V>

    /** The entry is expired or invalidated and the reload failed, so the old value is served as a fallback. */
    data class Stale<out V>(val value: V, val refreshFailure: Throwable?) : CacheResult<V>

    /** The load failed and nothing was cached. */
    data class Failed(val cause: Throwable?) : CacheResult<Nothing>
}
