package il.soulSalttrader.shabbattimes.infrastructure.cache

/** Identifies one cached value. Stores look entries up by [value] only. */
interface CacheKey {
    val value: String
}
