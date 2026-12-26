package com.example

import com.example.ai.AiCachePolicy
import com.example.ai.SingleFlight
import com.example.data.ExpiringCache
import com.example.data.Season
import com.example.data.WeatherCondition
import com.example.i18n.AppLanguage
import com.example.ui.components.DEFAULT_PAGE_SIZE
import com.example.ui.components.MAX_PAGE_SIZE
import com.example.ui.components.nextPageCount
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class ExpiringCacheTest {

    @Test
    fun returnsStoredValue() {
        val cache = ExpiringCache<String, String>(ttlMillis = 1_000L, clock = { 0L })
        cache.put("a", "1")
        assertEquals("1", cache.get("a"))
    }

    @Test
    fun expiresAfterTtl() {
        var now = 0L
        val cache = ExpiringCache<String, String>(ttlMillis = 1_000L, clock = { now })
        cache.put("a", "1")
        now = 999L
        assertEquals("1", cache.get("a"))
        now = 1_000L
        assertNull(cache.get("a"))
    }

    @Test
    fun evictsLeastRecentlyUsedBeyondMaxEntries() {
        val cache = ExpiringCache<Int, Int>(ttlMillis = 60_000L, maxEntries = 2, clock = { 0L })
        cache.put(1, 1)
        cache.put(2, 2)
        cache.get(1)
        cache.put(3, 3)
        assertNotNull(cache.get(1))
        assertNull(cache.get(2))
        assertEquals(2, cache.size())
    }

    @Test
    fun clearDropsEverything() {
        val cache = ExpiringCache<String, String>(ttlMillis = 60_000L, clock = { 0L })
        cache.put("a", "1")
        cache.clear()
        assertNull(cache.get("a"))
        assertEquals(0, cache.size())
    }
}

class SingleFlightTest {

    @Test
    fun identicalConcurrentRequestsShareOneResponse() = runBlocking {
        val calls = AtomicInteger(0)
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        val first = async(Dispatchers.Default) {
            SingleFlight.run("identify:abc") {
                calls.incrementAndGet()
                started.complete(Unit)
                release.await()
                "result"
            }
        }
        started.await()

        val second = async(Dispatchers.Default) {
            SingleFlight.run("identify:abc") {
                calls.incrementAndGet()
                "other"
            }
        }

        delay(100)
        release.complete(Unit)

        assertEquals("result", first.await())
        assertEquals("result", second.await())
        assertEquals(1, calls.get())
    }

    @Test
    fun differentKeysRunSeparately() = runBlocking {
        val calls = AtomicInteger(0)
        val a = async(Dispatchers.Default) { SingleFlight.run("k1") { calls.incrementAndGet(); "one" } }
        val b = async(Dispatchers.Default) { SingleFlight.run("k2") { calls.incrementAndGet(); "two" } }
        assertEquals("one", a.await())
        assertEquals("two", b.await())
        assertEquals(2, calls.get())
    }

    @Test
    fun failureIsSharedAndKeyIsReleasedForALaterRetry() = runBlocking {
        val calls = AtomicInteger(0)
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        val first = async(Dispatchers.Default) {
            runCatching {
                SingleFlight.run("diagnose:xyz") {
                    calls.incrementAndGet()
                    started.complete(Unit)
                    release.await()
                    throw IllegalStateException("boom")
                }
            }
        }
        started.await()
        val second = async(Dispatchers.Default) {
            runCatching {
                SingleFlight.run("diagnose:xyz") {
                    calls.incrementAndGet()
                    "never"
                }
            }
        }

        delay(100)
        release.complete(Unit)
        first.await()
        second.await()
        assertEquals(1, calls.get())
        assertEquals(0, SingleFlight.inFlightCount())

        // A deliberate retry after the failure starts fresh.
        val retry = SingleFlight.run("diagnose:xyz") { calls.incrementAndGet(); "ok" }
        assertEquals("ok", retry)
        assertEquals(2, calls.get())
    }
}

class PagingTest {

    @Test
    fun defaultPageIsTwenty() {
        assertEquals(20, DEFAULT_PAGE_SIZE)
        assertEquals(20, nextPageCount(0))
        assertEquals(40, nextPageCount(20))
    }

    @Test
    fun pageSizeIsCappedAtOneHundred() {
        assertEquals(MAX_PAGE_SIZE, nextPageCount(0, pageSize = 500))
        assertTrue(nextPageCount(0, pageSize = 0) >= 1)
    }

    @Test
    fun neverExceedsMaxRows() {
        assertEquals(50, nextPageCount(40, pageSize = 20, maxRows = 50))
    }
}

class AiCacheKeyTest {

    @Test
    fun differentImagesNeverShareACacheEntry() {
        val a = AiCachePolicy.buildCacheKey(
            analysisType = "diagnose",
            imageSha256 = "hash-a",
            season = Season.SUMMER,
            weather = WeatherCondition.HOT_DRY,
            language = AppLanguage.EGYPTIAN_ARABIC
        )
        val b = AiCachePolicy.buildCacheKey(
            analysisType = "diagnose",
            imageSha256 = "hash-b",
            season = Season.SUMMER,
            weather = WeatherCondition.HOT_DRY,
            language = AppLanguage.EGYPTIAN_ARABIC
        )
        assertTrue(a != b)
    }

    @Test
    fun differentPlantContextsNeverShareACacheEntry() {
        val pothos = AiCachePolicy.buildCacheKey(
            analysisType = "diagnose",
            imageSha256 = "same-image",
            season = Season.SUMMER,
            weather = WeatherCondition.HOT_DRY,
            language = AppLanguage.EGYPTIAN_ARABIC,
            plantContext = "بوتس"
        )
        val rose = AiCachePolicy.buildCacheKey(
            analysisType = "diagnose",
            imageSha256 = "same-image",
            season = Season.SUMMER,
            weather = WeatherCondition.HOT_DRY,
            language = AppLanguage.EGYPTIAN_ARABIC,
            plantContext = "ورد"
        )
        assertTrue(pothos != rose)
    }

    @Test
    fun identifyAndDiagnoseNeverShareACacheEntry() {
        val identify = AiCachePolicy.buildCacheKey(
            analysisType = "identify",
            imageSha256 = "same-image",
            season = Season.WINTER,
            weather = WeatherCondition.MILD,
            language = AppLanguage.ENGLISH
        )
        val diagnose = AiCachePolicy.buildCacheKey(
            analysisType = "diagnose",
            imageSha256 = "same-image",
            season = Season.WINTER,
            weather = WeatherCondition.MILD,
            language = AppLanguage.ENGLISH
        )
        assertTrue(identify != diagnose)
    }
}
