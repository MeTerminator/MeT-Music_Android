package top.met6.music.mobile.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class LocalLibrarySettings(
    val enabled: Boolean = false,
    val endpoint: String = "",
    val preferLocalQuality: Boolean = true,
    val timeoutMs: Int = DEFAULT_TIMEOUT_MS,
) {
    companion object {
        const val DEFAULT_TIMEOUT_MS = 1500
        const val MIN_TIMEOUT_MS = 100
        const val MAX_TIMEOUT_MS = 30_000
    }
}

data class LocalLibraryTrack(
    val url: String,
    val level: String?,
    val label: String?,
    val format: String?,
) {
    val qualityLabel: String? get() = label ?: level ?: format?.uppercase()
}

class SongPlaybackMetadata internal constructor(
    internal val parameters: JsonObject,
    internal val response: JsonObject,
) {
    internal val cloudUrl: String?
        get() = ((response["data"] as? JsonArray)?.firstOrNull() as? JsonObject)
            ?.string("url")?.takeIf(String::isNotBlank)
}

interface LocalLibrary {
    fun isValidEndpoint(value: String): Boolean
    suspend fun lookup(settings: LocalLibrarySettings, metadata: SongPlaybackMetadata): LocalLibraryTrack?
}

internal fun JsonObject.string(key: String): String? =
    (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
