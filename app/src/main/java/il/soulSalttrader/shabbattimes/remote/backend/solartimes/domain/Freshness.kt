package il.soulSalttrader.shabbattimes.remote.backend.solartimes.domain

/**
 * How trustworthy a loaded value is.
 *
 * [Stale] means the value is past its time to live, or was invalidated, and the reload failed.
 * A value from a previous week has another date, so it is another key and is never served.
 */
sealed interface Freshness {
    data object Fresh : Freshness

    /** [refreshFailure] is why the reload failed. It may be null when the failure had no cause. */
    data class Stale(val refreshFailure: Throwable?) : Freshness
}

data class Loaded<out T>(val value: T, val freshness: Freshness)

fun worstOf(first: Freshness, second: Freshness): Freshness =
    first as? Freshness.Stale ?: second
