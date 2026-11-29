package top.met6.music.mobile.storage

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import top.met6.music.mobile.models.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CacheManagerTest {
    @Test
    fun cachingIsOffByDefaultAndKeepsExistingFiles() = runBlocking {
        val storage = MemoryStorage()
        storage.saveCacheFile("songs", "existing.mp3", byteArrayOf(1))
        val cache = CacheManager(storage)
        val remote = "https://example.invalid/song.mp3"

        assertNull(cache.getCachedSongUrl("existing"))
        assertEquals(remote, cache.getSongAudioUrl("existing", remote, waitForCache = true))
        assertEquals(remote, cache.getSongAudioUrl("new", remote, waitForCache = false))
        cache.saveSongMetadata(Song(id = "new", name = "New"), "hq")

        assertEquals(listOf("existing.mp3"), storage.listCacheFiles("songs"))
        assertEquals(emptyList(), storage.listCacheFiles("songs_metadata"))
        cache.setAudioCachingEnabled(true)
        assertEquals("file:///songs/existing.mp3", cache.getCachedSongUrl("existing"))
    }

    @Test
    fun disablingDuringDownloadReturnsStreamToWaitingPlayback() = runBlocking {
        val storage = MemoryStorage()
        val cache = CacheManager(storage, audioCachingEnabled = true)
        val requestStarted = CompletableDeferred<Unit>()
        val closeResponse = CountDownLatch(1)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/song.mp3") { request ->
            request.sendResponseHeaders(200, 1024)
            try {
                request.responseBody.flush()
                requestStarted.complete(Unit)
                closeResponse.await(10, TimeUnit.SECONDS)
            } finally {
                request.close()
            }
        }
        server.start()
        val remote = "http://127.0.0.1:${server.address.port}/song.mp3"
        try {
            withTimeout(5_000) {
                val playback = async { cache.getSongAudioUrl("song", remote, waitForCache = true) }
                requestStarted.await()
                cache.setAudioCachingEnabled(false)
                assertEquals(remote, playback.await())
                assertEquals(emptyList(), storage.listCacheFiles("songs"))
            }
        } finally {
            closeResponse.countDown()
            server.stop(0)
        }
    }

    private class MemoryStorage : PlatformStorage {
        private val files = ConcurrentHashMap<Pair<String, String>, ByteArray>()

        override fun saveText(key: String, value: String) = Unit
        override fun getText(key: String): String? = null
        override fun clearText(key: String) = Unit

        override suspend fun saveCacheFile(category: String, name: String, data: ByteArray) {
            files[category to name] = data
        }

        override suspend fun getCacheFile(category: String, name: String) = files[category to name]
        override suspend fun getCacheUrl(category: String, name: String): String? =
            "file:///$category/$name".takeIf { files.containsKey(category to name) }

        override suspend fun clearCache(category: String) {
            files.keys.removeIf { it.first == category }
        }

        override suspend fun getCacheSize(category: String): Long =
            files.entries.filter { it.key.first == category }.sumOf { it.value.size.toLong() }

        override suspend fun listCacheFiles(category: String): List<String> =
            files.keys.filter { it.first == category }.map { it.second }

        override suspend fun deleteCacheFile(category: String, name: String): Boolean =
            files.remove(category to name) != null

        override suspend fun getCacheFileSize(category: String, name: String): Long =
            files[category to name]?.size?.toLong() ?: 0L
    }
}
