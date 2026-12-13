package il.soulSalttrader.shabbattimes.infrastructure.cache

/**
 * Receives cache-internal problems that never fail a request (store errors).
 *
 * [cause] may quote user data (coordinates, for example), so a production implementation should log
 * only its type, not its message.
 */
fun interface CacheErrorReporter {
    fun report(cache: String, operation: String, cause: Exception)

    companion object {
        val None = CacheErrorReporter { _, _, _ -> }
    }
}
