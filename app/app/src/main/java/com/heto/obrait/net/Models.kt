package com.heto.obrait.net

import org.json.JSONArray
import org.json.JSONObject

/** A track exactly as the Obrait API returns it. */
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val cover: String? = null,
    val coverV: String? = null,
    val durationMs: Long? = null,
    val plays: Int = 0,
    val likes: Int = 0,
    val createdAt: Long = 0L,
    val liked: Boolean = false,
    val streamUrl: String? = null,
    val username: String? = null,
    val displayName: String? = null,
    val verified: Boolean = false,
    val avatar: Boolean = false,
) {
    val hasCover: Boolean get() = cover != null && cover != "none"
    /** Deterministic fallback gradient index so a coverless track still looks intentional. */
    val artIndex: Int get() = (id.fold(0) { h, c -> h * 31 + c.code }) .let { Math.abs(it) % 6 }
}

data class Artist(
    val username: String,
    val displayName: String,
    val verified: Boolean = false,
    val avatar: Boolean = false,
    val followers: Int = 0,
    val following: Int = 0,
    val tracks: Int = 0,
    val isFollowing: Boolean = false,
    val bio: String? = null,
)

data class User(
    val username: String,
    val displayName: String,
    val verified: Boolean = false,
    val avatar: Boolean = false,
    val email: String? = null,
    val phone: String? = null,
    val isAdmin: Boolean = false,
)

data class Playlist(
    val id: String,
    val title: String,
    val cover: String? = null,
    val count: Int = 0,
    val ownerUsername: String? = null,
    val ownerDisplayName: String? = null,
    val tracks: List<Track> = emptyList(),
)

data class Crew(
    val id: String,
    val title: String,
    val members: Int = 0,
    val tracks: List<Track> = emptyList(),
)

data class Note(val id: String, val atMs: Long, val url: String?)

data class RadioState(
    val mode: String = "egypt",
    val live: Boolean = true,
    val serverNow: Long = 0L,
    val epoch: Long = 0L,
    val totalMs: Long = 0L,
    val offsetMs: Long = 0L,
    val slotMs: Long = 180_000L,
    val track: Track? = null,
    val next: Track? = null,
    val queue: List<Track> = emptyList(),
)

data class ExploreData(val fresh: List<Track> = emptyList(), val charts: List<Track> = emptyList())

data class Hero(val label: String?, val sub: String?, val track: Track?)

/** --- parsing helpers: the API is JSON and sometimes omits fields --- */

fun JSONObject.optStr(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() && it != "null" }

fun JSONObject.toTrack(): Track {
    val u = optJSONObject("user")
    return Track(
        id = optString("id"),
        title = optString("title").ifEmpty { "بدون اسم" },
        artist = optString("artist").ifEmpty { u?.optString("displayName").orEmpty() },
        cover = optStr("cover"),
        coverV = optStr("coverV"),
        durationMs = if (isNull("durationMs")) null else optLong("durationMs"),
        plays = optInt("plays"),
        likes = optInt("likes"),
        createdAt = optLong("createdAt"),
        liked = optBoolean("liked"),
        streamUrl = optStr("streamUrl"),
        username = u?.optStr("username"),
        displayName = u?.optStr("displayName"),
        verified = u?.optBoolean("verified") ?: false,
        avatar = u?.optBoolean("avatar") ?: false,
    )
}

fun JSONObject.toUser(): User? {
    val o = optJSONObject("user") ?: return null
    return User(
        username = o.optString("username"),
        displayName = o.optString("displayName").ifEmpty { o.optString("username") },
        verified = o.optBoolean("verified"),
        avatar = o.optBoolean("avatar"),
        email = o.optStr("email"),
        phone = o.optStr("phone"),
        isAdmin = o.optBoolean("admin") || o.optBoolean("isAdmin"),
    )
}

fun JSONObject.toArtist(): Artist = Artist(
    username = optString("username"),
    displayName = optString("displayName").ifEmpty { optString("username") },
    verified = optBoolean("verified"),
    avatar = optBoolean("avatar"),
    followers = optInt("followers"),
    following = optInt("following"),
    tracks = optInt("tracks"),
    isFollowing = optBoolean("isFollowing"),
    bio = optStr("bio"),
)

fun JSONArray?.tracks(): List<Track> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i -> optJSONObject(i)?.toTrack() }
}

fun JSONArray?.artists(): List<Artist> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i -> optJSONObject(i)?.toArtist() }
}
