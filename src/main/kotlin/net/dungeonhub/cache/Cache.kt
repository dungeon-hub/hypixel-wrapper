package net.dungeonhub.cache

import net.dungeonhub.cache.memory.CacheElement
import java.time.Duration
import java.time.Instant
import java.util.function.Function
import java.util.stream.Stream

interface Cache<T, K> {
    fun retrieve(key: K): T? {
        return retrieveElement(key)?.value
    }

    fun retrieveElement(key: K): CacheElement<T>?

    fun retrieveAll(): Stream<T> {
        return retrieveAllElements().map { it.value }
    }

    fun retrieveAllElements(): Stream<CacheElement<T>>

    fun store(value: T, waitForInsertion: Boolean = false)

    fun invalidateEntry(key: K)
}

/**
 * Retrieves the latest cached element within the inclusive tolerance window
 * `[instant - tolerance, instant + tolerance]` around [instant].
 *
 * When the cache retains history ([HistoricalCache]), the latest element within the window is
 * queried through [HistoricalCache.retrieveElementAt]. With a purely in-memory cache, only the
 * latest cached element is considered. If the historical query finds nothing, the latest cached
 * element is used as a fallback. Returns `null` when no element falls within the tolerance
 * window, since using a snapshot outside of it would produce inaccurate results.
 */
@Suppress("UNCHECKED_CAST")
fun <T, K> Cache<T, K>.retrieveElementNear(key: K, instant: Instant, tolerance: Duration): CacheElement<T>? {
    val before = runCatching { instant.plus(tolerance) }.getOrNull() ?: return null
    val after = runCatching { instant.minus(tolerance) }.getOrNull() ?: return null

    val element = (this as? HistoricalCache<T, K>)?.retrieveElementAt(
        key,
        before = before,
        after = after
    ) ?: retrieveElement(key)

    return element?.takeIf {
        !it.timeAdded.isBefore(after) && !it.timeAdded.isAfter(before)
    }
}

fun <T> Stream<T?>.filterNotNull(): Stream<T> {
    return this.filter { it != null }.map {
        @Suppress("UNCHECKED_CAST") // It is indeed checked, see the previous statement
        it as T
    }
}

fun <T, R> Stream<T>.mapNotNull(mapper: Function<in T, out R?>): Stream<R> {
    return this.map(mapper).filterNotNull()
}
