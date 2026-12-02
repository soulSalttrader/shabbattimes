package il.soulSalttrader.shabbattimes.common

import kotlin.coroutines.cancellation.CancellationException

/**
 * [runCatching] that never swallows cancellation.
 * Use it around anything that suspends.
 * Errors (OutOfMemoryError, ...) are not captured either.
 */
suspend inline fun <T> suspendRunCatching(
    block: suspend () -> T,
): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
