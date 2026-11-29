package top.met6.music.mobile.api

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.serialization.kotlinx.json.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import top.met6.music.mobile.storage.getCurrentTimeMs
import top.met6.music.mobile.models.*

@Serializable
data class CreateRoomResponse(
    val code: String? = null
)

@Serializable
data class CheckRoomResponse(
    val exists: Boolean = false
)

@Serializable
data class RenewRoomRequest(
    val code: String
)

@Serializable
data class RenewRoomResponse(
    val status: String? = null,
    @SerialName("expires_at") val expiresAt: Double? = null,
    val detail: String? = null
)

@Serializable
data class ServerTimeResponse(
    @SerialName("server_time") val serverTime: Double
)

val httpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            prettyPrint = true
            isLenient = true
        })
    }
    install(WebSockets)
}

object ApiClient {
    private const val BASE_URL = "https://music.met6.top:444/api/web"
    private const val ROOM_BASE_URL = "https://music.met6.top:444/api/room"

    suspend fun getUserPlaylists(uid: String, platform: MusicPlatform = MusicPlatform.QQ): UserPlaylistsResponse {
        val timestamp = (0..99999999).random().toString()
        return httpClient.get("$BASE_URL/user/playlist") {
            parameter("platform", platform.apiValue)
            parameter("uid", uid)
            parameter("limit", 100)
            parameter("timestamp", timestamp)
        }.body()
    }

    suspend fun getPlaylistDetail(id: String, platform: MusicPlatform = MusicPlatform.QQ): PlaylistDetail {
        val timestamp = (0..99999999).random().toString()
        return httpClient.get("$BASE_URL/playlist/detail") {
            parameter("platform", platform.apiValue)
            parameter("id", id)
            parameter("timestamp", timestamp)
        }.body()
    }

    suspend fun getPlaylistTracks(id: String, limit: Int = 500, platform: MusicPlatform = MusicPlatform.QQ): PlaylistTracksResponse {
        val timestamp = (0..99999999).random().toString()
        return httpClient.get("$BASE_URL/playlist/track/all") {
            parameter("platform", platform.apiValue)
            parameter("id", id)
            parameter("limit", limit)
            parameter("timestamp", timestamp)
        }.body()
    }

    suspend fun getSongUrl(id: String, level: String = "hq", platform: MusicPlatform = MusicPlatform.QQ): SongUrlResponse {
        val timestamp = (0..99999999).random().toString()
        return httpClient.get("$BASE_URL/song/url/v1") {
            parameter("platform", platform.apiValue)
            parameter("id", id)
            parameter("level", level)
            parameter("timestamp", timestamp)
        }.body()
    }

    internal suspend fun getSongPlaybackMetadata(song: Song, level: String): SongPlaybackMetadata? {
        val id = if (song.source == MusicPlatform.NETEASE) {
            song.id.toLongOrNull()?.let(::JsonPrimitive) ?: JsonPrimitive(song.id)
        } else {
            JsonPrimitive(song.id)
        }
        val parameters = buildMap {
            put("platform", JsonPrimitive(song.source.apiValue))
            put("id", id)
            put("level", JsonPrimitive(level))
            put("audio_api", JsonPrimitive(2))
            if (song.source == MusicPlatform.QQ) put("codecs", JsonPrimitive("mp3,aac,flac,ogg"))
            put("timestamp", JsonPrimitive(getCurrentTimeMs()))
        }
        val response = httpClient.get("$BASE_URL/song/url/v1") {
            parameters.forEach { (key, value) -> parameter(key, value.contentOrNull) }
        }
        if (!response.status.isSuccess()) return null
        val body = Json.parseToJsonElement(response.bodyAsText()) as? JsonObject ?: return null
        if (body["data"] !is JsonArray || body["code"] != JsonPrimitive(200)) return null
        return SongPlaybackMetadata(JsonObject(parameters), body)
    }

    suspend fun getSongLyric(id: String, platform: MusicPlatform = MusicPlatform.QQ): LyricResponse {
        return httpClient.get("$BASE_URL/lyric/new") {
            parameter("platform", platform.apiValue)
            parameter("id", id)
        }.body()
    }

    suspend fun getTtmlLyric(mid: String, platform: MusicPlatform = MusicPlatform.QQ): TtmlLyricResponse {
        return httpClient.get("$BASE_URL/lyric/ttml") {
            parameter("platform", platform.apiValue)
            parameter("mid", mid)
        }.body()
    }

    // --- Listen Together Room APIs ---
    suspend fun checkRoom(code: String): CheckRoomResponse {
        return httpClient.get("$ROOM_BASE_URL/check") {
            parameter("code", code)
        }.body()
    }

    suspend fun createRoom(): CreateRoomResponse {
        return httpClient.post("$ROOM_BASE_URL/create").body()
    }

    suspend fun renewRoom(code: String): RenewRoomResponse {
        return httpClient.post("$ROOM_BASE_URL/renew") {
            contentType(ContentType.Application.Json)
            setBody(RenewRoomRequest(code))
        }.body()
    }

    suspend fun getServerTime(): ServerTimeResponse {
        return httpClient.get("$ROOM_BASE_URL/time").body()
    }
}
