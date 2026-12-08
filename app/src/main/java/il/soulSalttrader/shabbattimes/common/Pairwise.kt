package il.soulSalttrader.shabbattimes.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Emits (previous, current) for every value after the first. The first value only becomes
 * "previous", so a flow with fewer than two values emits nothing.
 *
 * Replaces `drop(1)` wherever the previous value is needed: dropping the first value would also
 * throw away the very value the second one has to be compared with.
 */
internal fun <T> Flow<T>.pairwise(): Flow<Pair<T, T>> = flow {
    var previous: T? = null
    var hasPrevious = false // not `previous != null`: T may itself be nullable
    collect { current ->
        if (hasPrevious) {
            @Suppress("UNCHECKED_CAST")
            val before = previous as T
            emit(before to current)
        }
        previous = current
        hasPrevious = true
    }
}
