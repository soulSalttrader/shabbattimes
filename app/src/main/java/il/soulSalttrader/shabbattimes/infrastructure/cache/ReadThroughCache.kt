package il.soulSalttrader.shabbattimes.infrastructure.cache

import il.soulSalttrader.shabbattimes.network.NetworkResult
import kotlinx.coroutines.CancellationException
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Cache-first: serves a fresh entry, otherwise loads, stores a success and returns it.
 * Failures are never stored. When a reload fails, an old entry is served as [CacheResult.Stale].
 * Cache problems (store errors, a failing [onStoreError]) never fail the request.
 *
 * Single-flight: callers asking for the same key share one load.
 * The load runs in [scope], not in the caller, so a cancelled caller (a restarted flatMapLatest,
 * for example) only stops waiting: the load finishes, stores its result and the next caller joins or hits it.
 * [scope] must outlive the callers and use a SupervisorJob.
 *
 * Time to live counts from the start of the request, not from its end. That is deliberate: the start time is also
 * what is compared with an invalidation, and it errs on the safe side (entries expire slightly early).
 */
class ReadThroughCache<V : Any>(
    private val store: CacheStore<V>,
    private val ttlPolicy: TtlPolicy,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val onStoreError: (operation: String, cause: Exception) -> Unit = { _, _ -> },
) {
    /**
     * One call of [invalidate]. Flights remember the invalidation they started under and are compared by identity,
     * so "before or after" is exact even when the clock did not move between the two.
     */
    private class Invalidation(val at: Instant)

    private class InFlight<V : Any>(val invalidation: Invalidation) {
        // assigned under the mutex before the flight is registered, so every reader sees it
        lateinit var result: Deferred<NetworkResult<V>>
    }

    private val mutex = Mutex()
    private val inFlight = HashMap<String, InFlight<V>>()

    // In memory on purpose: after a process restart nothing is invalidated, and stored entries stay valid until their TTL.
    @Volatile
    private var invalidation = Invalidation(Instant.DISTANT_PAST)

    /**
     * Marks every entry stored so far as needing a reload. Old values stay available as a fallback.
     * Loads that started before this call are never joined and their results are not stored.
     */
    fun invalidate() {
        invalidation = Invalidation(clock.now())
    }

    suspend fun getOrLoad(key: CacheKey, load: suspend () -> NetworkResult<V>): CacheResult<V> {
        val current = invalidation
        // taken before the load, see CacheEntry.createdAt; strictly after the latest invalidation, even in the same tick
        val requestedAt = maxOf(clock.now(), current.at + TICK)
        val cached = softFail("find") { store.find(key) }

        if (cached != null && cached.isFreshAt(requestedAt, current)) {
            return CacheResult.Fresh(cached.value)
        }

        return when (val loaded = joinOrStart(key, current, requestedAt, load).await()) {
            is NetworkResult.Success -> CacheResult.Fresh(loaded.data)
            is NetworkResult.Failure ->
                cached?.let { CacheResult.Stale(it.value, loaded.cause) } ?: CacheResult.Failed(loaded.cause)
        }
    }

    private suspend fun joinOrStart(
        key: CacheKey,
        under: Invalidation,
        requestedAt: Instant,
        load: suspend () -> NetworkResult<V>,
    ): Deferred<NetworkResult<V>> {
        val (flight, isNew) = mutex.withLock {
            val running = inFlight[key.value]?.takeIf { it.invalidation === under }
            if (running != null) {
                running to false
            } else {
                val created = InFlight<V>(under)
                created.result = scope.async(start = CoroutineStart.LAZY) { fetch(key, created, requestedAt, load) }
                inFlight[key.value] = created // replaces a flight that started before an invalidation
                created to true
            }
        }
        // Started outside the lock (an inline dispatcher would re-enter it).
        // If the starter is cancelled first, the next awaiter starts it.
        if (isNew) flight.result.start()
        return flight.result
    }

    private suspend fun fetch(
        key: CacheKey,
        flight: InFlight<V>,
        requestedAt: Instant,
        load: suspend () -> NetworkResult<V>,
    ): NetworkResult<V> =
        try {
            val loaded = load()
            // Not stored after an invalidation: it asked before, so its data is what the invalidation distrusts.
            // The caller that started it still gets the value. The check is not atomic with the write:
            // an invalidation in between leaves an entry that is not fresh anyway, and the store's conditional
            // write keeps a newer entry safe.
            if (loaded is NetworkResult.Success && invalidation === flight.invalidation) {
                softFail("upsert") {
                    store.upsert(
                        key,
                        CacheEntry(
                            value = loaded.data,
                            createdAt = requestedAt,
                            expiresAt = requestedAt + ttlPolicy.timeToLiveFor(key),
                        ),
                    )
                }
            }
            loaded
        } finally {
            // after the store write, so a caller arriving now either joins this flight or finds the entry
            withContext(NonCancellable) {
                mutex.withLock { if (inFlight[key.value] === flight) inFlight.remove(key.value) }
            }
        }

    // strict ">": an entry created at the very instant of an invalidation counts as invalidated
    private fun CacheEntry<V>.isFreshAt(now: Instant, current: Invalidation): Boolean =
        createdAt > current.at && now < expiresAt

    private inline fun <T> softFail(operation: String, block: () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reportStoreError(operation, e)
            null
        }

    // a failing reporter must never fail the request
    private fun reportStoreError(operation: String, cause: Exception) {
        try {
            onStoreError(operation, cause)
        } catch (_: Exception) {
            // nothing sensible left to do
        }
    }

    private companion object {
        val TICK = 1.nanoseconds
    }
}
