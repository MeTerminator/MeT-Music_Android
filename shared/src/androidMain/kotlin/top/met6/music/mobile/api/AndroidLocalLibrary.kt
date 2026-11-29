package top.met6.music.mobile.api

import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.URI

internal object AndroidLocalLibrary : LocalLibrary {
    override fun isValidEndpoint(value: String): Boolean = endpoint(value) != null

    override suspend fun lookup(
        settings: LocalLibrarySettings,
        metadata: SongPlaybackMetadata,
    ): LocalLibraryTrack? {
        val endpoint = endpoint(settings.endpoint) ?: return null
        val payload = JsonObject(
            metadata.parameters + metadata.response.filterKeys { it == "data" || it == "code" } +
                ("prefer_local_quality" to JsonPrimitive(settings.preferLocalQuality))
        )
        return withTimeoutOrNull(settings.timeoutMs.toLong()) {
            try {
                val response = httpClient.post(endpoint.toASCIIString()) {
                    contentType(ContentType.Application.Json)
                    setBody(payload.toString())
                }
                if (!response.status.isSuccess()) return@withTimeoutOrNull null
                parseLocalLibraryTrack(endpoint, Json.parseToJsonElement(response.bodyAsText()) as? JsonObject)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun endpoint(value: String): URI? =
        parseUri(value)?.takeIf { it.isHttpUrl() && it.rawFragment == null }

    private fun parseLocalLibraryTrack(endpoint: URI, response: JsonObject?): LocalLibraryTrack? {
        if (response?.get("use_local") != JsonPrimitive(true)) return null
        val link = response.string("url")?.takeIf(String::isNotBlank) ?: return null
        val reference = parseUri(link) ?: return null
        val url = when {
            reference.isAbsolute -> reference
            link.trimStart().startsWith("?") -> parseUri(endpoint.toASCIIString().substringBefore('?') + link.trim())
            else -> endpoint.resolve(reference)
        }?.takeIf { it.isHttpUrl() } ?: return null
        val quality = response["quality"]?.let { it as? JsonObject ?: return null }
        val level = quality?.string("level")?.trim()
        val label = quality?.string("label")?.trim()
        val format = quality?.string("format")?.trim()?.lowercase()
        if (quality != null &&
            (("level" in quality && level.isNullOrEmpty()) ||
                ("label" in quality && label.isNullOrEmpty()) ||
                ("format" in quality && format !in supportedFormats))
        ) return null

        return LocalLibraryTrack(url.toASCIIString(), level, label, format)
    }

    private fun parseUri(value: String): URI? = try {
        URI(value.trim())
    } catch (_: java.net.URISyntaxException) {
        null
    }

    private fun URI.isHttpUrl(): Boolean =
        (scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)) && !host.isNullOrEmpty() &&
            rawUserInfo == null && port in -1..65535

    private val supportedFormats = setOf(
        "mp3", "mpeg", "m4a", "mp4", "aac", "ogg", "oga", "opus", "wav", "wave", "flac", "webm", "weba"
    )
}
