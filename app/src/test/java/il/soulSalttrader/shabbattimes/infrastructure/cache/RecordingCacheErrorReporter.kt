package il.soulSalttrader.shabbattimes.infrastructure.cache

internal class RecordingCacheErrorReporter : CacheErrorReporter {
    data class Report(val cache: String, val operation: String, val cause: Exception)

    val reports = mutableListOf<Report>()

    override fun report(cache: String, operation: String, cause: Exception) {
        reports += Report(cache, operation, cause)
    }
}
