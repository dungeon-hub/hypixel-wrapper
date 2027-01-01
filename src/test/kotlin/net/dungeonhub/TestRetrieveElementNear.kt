package net.dungeonhub

import net.dungeonhub.cache.Cache
import net.dungeonhub.cache.HistoricalCache
import net.dungeonhub.cache.memory.CacheElement
import net.dungeonhub.cache.retrieveElementNear
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.util.stream.Stream
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TestRetrieveElementNear {
    private val boundary = Instant.parse("2025-01-01T12:00:00Z")
    private val tolerance = Duration.ofMinutes(30)

    @Test
    fun testInMemoryCacheAcceptsElementWithinTolerance() {
        val cache = FakeCache(mapOf("key" to listOf(elementAt("value", boundary))))

        assertEquals("value", cache.retrieveElementNear("key", boundary, tolerance)?.value)
    }

    @Test
    fun testInMemoryCacheRejectsElementOutsideTolerance() {
        val cache = FakeCache(mapOf("key" to listOf(elementAt("value", boundary.plus(Duration.ofMinutes(31))))))

        assertNull(cache.retrieveElementNear("key", boundary, tolerance))
    }

    @Test
    fun testInMemoryCacheRejectsMissingKey() {
        val cache = FakeCache<String, String>(emptyMap())

        assertNull(cache.retrieveElementNear("key", boundary, tolerance))
    }

    @Test
    fun testToleranceBoundsAreInclusive() {
        val beforeCache = FakeCache(mapOf("key" to listOf(elementAt("before", boundary.minus(tolerance)))))
        val afterCache = FakeCache(mapOf("key" to listOf(elementAt("after", boundary.plus(tolerance)))))

        assertEquals("before", beforeCache.retrieveElementNear("key", boundary, tolerance)?.value)
        assertEquals("after", afterCache.retrieveElementNear("key", boundary, tolerance)?.value)
    }

    @Test
    fun testHistoricalCacheReturnsLatestElementWithinWindow() {
        val cache = FakeHistoricalCache(
            mapOf(
                "key" to listOf(
                    elementAt("old", boundary.minus(Duration.ofMinutes(29))),
                    elementAt("middle", boundary.minus(Duration.ofMinutes(10))),
                    elementAt("latest", boundary.plus(Duration.ofMinutes(5))),
                    elementAt("too-new", boundary.plus(Duration.ofHours(1)))
                )
            )
        )

        assertEquals("latest", cache.retrieveElementNear("key", boundary, tolerance)?.value)
    }

    @Test
    fun testHistoricalCacheRejectsWhenNothingWithinWindow() {
        val cache = FakeHistoricalCache(
            mapOf(
                "key" to listOf(
                    elementAt("old", boundary.minus(Duration.ofMinutes(31))),
                    elementAt("too-new", boundary.plus(Duration.ofDays(1)))
                )
            )
        )

        assertNull(cache.retrieveElementNear("key", boundary, tolerance))
    }

    @Test
    fun testHistoricalCacheFallsBackToLatestElement() {
        val cache = object : FakeHistoricalCache<String, String>(emptyMap()) {
            override fun retrieveElementAt(key: String, before: Instant?, after: Instant?): CacheElement<String>? = null
        }
        cache.elements["key"] = mutableListOf(elementAt("fallback", boundary))

        assertEquals("fallback", cache.retrieveElementNear("key", boundary, tolerance)?.value)
    }

    @Test
    fun testExtremeInstantReturnsNullInsteadOfThrowing() {
        val cache = FakeCache(mapOf("key" to listOf(elementAt("value", boundary))))

        assertNull(cache.retrieveElementNear("key", Instant.MAX, tolerance))
        assertNull(cache.retrieveElementNear("key", Instant.MIN, tolerance))
    }

    private fun elementAt(value: String, timeAdded: Instant) = CacheElement(timeAdded, value)

    private open class FakeCache<T, K>(elements: Map<K, List<CacheElement<T>>>) : Cache<T, K> {
        val elements: MutableMap<K, MutableList<CacheElement<T>>> =
            elements.mapValues { it.value.toMutableList() }.toMutableMap()

        override fun retrieveElement(key: K): CacheElement<T>? = elements[key]?.maxByOrNull { it.timeAdded }

        override fun retrieveAllElements(): Stream<CacheElement<T>> = elements.values.flatten().stream()

        override fun store(value: T, waitForInsertion: Boolean) = Unit

        override fun invalidateEntry(key: K) = Unit
    }

    private open class FakeHistoricalCache<T, K>(elements: Map<K, List<CacheElement<T>>>) :
        FakeCache<T, K>(elements), HistoricalCache<T, K> {
        override fun retrieveElementAt(key: K, before: Instant?, after: Instant?): CacheElement<T>? {
            if (before != null && after != null && before.isBefore(after)) return null

            return elements[key].orEmpty().filter { element ->
                (before == null || !element.timeAdded.isAfter(before)) &&
                    (after == null || !element.timeAdded.isBefore(after))
            }.maxByOrNull { it.timeAdded }
        }
    }
}
