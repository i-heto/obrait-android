package com.heto.obrait.net

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Every failure the UI can show. Never a raw exception. */
sealed class ApiError(message: String) : Exception(message) {
    class Network(message: String) : ApiError(message)
    class Server(val code: Int, message: String) : ApiError(message)
    class NotLoggedIn : ApiError("محتاج تسجل دخول الأول")
    class Parse(message: String) : ApiError(message)
}

fun Throwable.friendly(): String = when (this) {
    is ApiError -> message ?: "حصلت مشكلة"
    is IOException -> "مفيش نت — اتأكد من الاتصال وجرب تاني"
    else -> "حصلت مشكلة، جرب تاني"
}

/**
 * Persists the session cookie across launches. Plain SharedPreferences is fine here because
 * the manifest sets allowBackup=false, so the session is never copied into auto-backup.
 */
private class PrefsCookieJar(context: Context) : CookieJar {
    private val prefs = context.getSharedPreferences("obrait_cookies", Context.MODE_PRIVATE)

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val e = prefs.edit()
        cookies.forEach { c ->
            if (c.expiresAt < System.currentTimeMillis()) e.remove(key(url, c.name))
            else e.putString(key(url, c.name), c.toString())
        }
        e.apply()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val out = ArrayList<Cookie>()
        for (k in prefs.all.keys) {
            if (!k.startsWith(url.host)) continue
            val raw = prefs.getString(k, null) ?: continue
            Cookie.parse(url, raw)?.let { if (it.expiresAt > System.currentTimeMillis()) out.add(it) }
        }
        return out
    }

    private fun key(url: HttpUrl, name: String) = "${url.host}|$name"

    fun clear() = prefs.edit().clear().apply()
}

class Api(context: Context) {

    companion object {
        const val BASE = "https://obrait.cc.cd"
    }

    private val jar = PrefsCookieJar(context.applicationContext)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(jar)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** Shared so the media stack can reuse the session cookie for private streams. */
    fun httpClient(): OkHttpClient = client

    private val json = "application/json; charset=utf-8".toMediaType()

    private suspend fun raw(
        path: String,
        method: String = "GET",
        body: RequestBody? = null,
        headers: Map<String, String> = emptyMap(),
    ): String = withContext(Dispatchers.IO) {
        val b = Request.Builder().url(BASE + path)
        headers.forEach { (k, v) -> b.header(k, v) }
        when (method) {
            "GET" -> b.get()
            "DELETE" -> b.delete()
            else -> b.method(method, body ?: ByteArray(0).toRequestBody(json))
        }
        val res = try {
            client.newCall(b.build()).execute()
        } catch (e: IOException) {
            throw ApiError.Network(e.message ?: "network")
        }
        res.use { r ->
            val text = try { r.body?.string().orEmpty() } catch (e: IOException) { "" }
            if (!r.isSuccessful) {
                val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: when (r.code) {
                        401, 403 -> "محتاج تسجل دخول الأول"
                        404 -> "مش موجود"
                        429 -> "استنى شوية وجرب تاني"
                        in 500..599 -> "السيرفر مش متاح دلوقتي"
                        else -> "حصلت مشكلة (${r.code})"
                    }
                if (r.code == 401 || r.code == 403) throw ApiError.NotLoggedIn()
                throw ApiError.Server(r.code, msg)
            }
            text
        }
    }

    private suspend fun obj(path: String, method: String = "GET", body: RequestBody? = null): JSONObject =
        try {
            val t = raw(path, method, body)
            if (t.isBlank()) JSONObject() else JSONObject(t)
        } catch (e: org.json.JSONException) {
            throw ApiError.Parse("رد غير متوقع من السيرفر")
        }

    private fun jsonBody(o: JSONObject): RequestBody = o.toString().toRequestBody(json)

    /* ---------------- feed, explore, discovery ---------------- */

    suspend fun health(): Boolean = runCatching { obj("/api/health").optBoolean("ok") }.getOrDefault(false)

    suspend fun feed(): List<Track> = obj("/api/feed").optJSONArray("tracks").tracks()

    suspend fun explore(): ExploreData {
        val o = obj("/api/explore")
        return ExploreData(o.optJSONArray("new").tracks(), o.optJSONArray("charts").tracks())
    }

    suspend fun hero(): Hero? {
        val o = obj("/api/hero")
        val t = o.optJSONObject("track")?.toTrack() ?: return null
        return Hero(o.optStr("label"), o.optStr("sub"), t)
    }

    suspend fun recs(): List<Track> = obj("/api/recs").optJSONArray("forYou").tracks()

    suspend fun upNext(trackId: String): List<Track> =
        obj("/api/recs?track=$trackId").optJSONArray("upNext").tracks()

    suspend fun search(q: String): Pair<List<Track>, List<Artist>> {
        val o = obj("/api/search?q=${java.net.URLEncoder.encode(q, "UTF-8")}")
        return o.optJSONArray("tracks").tracks() to o.optJSONArray("artists").artists()
    }

    suspend fun twins(): List<Artist> = obj("/api/twins").optJSONArray("twins").artists()

    suspend fun onboardingArtists(): List<Artist> =
        obj("/api/onboarding/artists").optJSONArray("artists").artists()

    suspend fun saveOnboarding(usernames: List<String>): User? {
        val a = org.json.JSONArray(); usernames.forEach { a.put(it) }
        return obj("/api/onboarding", "POST", jsonBody(JSONObject().put("artists", a))).toUser()
    }

    /* ---------------- track actions ---------------- */

    suspend fun track(id: String): Track? = obj("/api/tracks/$id").optJSONObject("track")?.toTrack()

    suspend fun play(id: String): Int? = obj("/api/tracks/$id/play", "POST").optInt("plays")

    suspend fun like(id: String): Pair<Boolean, Int> {
        val o = obj("/api/tracks/$id/like", "POST")
        return o.optBoolean("liked") to o.optInt("likes")
    }

    suspend fun deleteTrack(id: String) { obj("/api/tracks/$id", "DELETE") }

    suspend fun editTrack(id: String, title: String, artist: String) {
        obj("/api/tracks/$id", "PATCH", jsonBody(JSONObject().put("title", title).put("artist", artist)))
    }

    suspend fun report(trackId: String, reason: String) {
        obj("/api/report", "POST", jsonBody(JSONObject().put("trackId", trackId).put("reason", reason)))
    }

    suspend fun notes(id: String): List<Note> {
        val a = obj("/api/tracks/$id/notes").optJSONArray("notes") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { Note(it.optString("id"), it.optLong("atMs"), it.optStr("url")) }
        }
    }

    suspend fun onePlay(trackId: String): String? = obj("/api/tracks/$trackId/oneplay", "POST").optStr("path")

    suspend fun resolveOnePlay(token: String): Track? =
        obj("/api/oneplay/${java.net.URLEncoder.encode(token, "UTF-8")}").optJSONObject("track")?.toTrack()

    /* ---------------- stream + cover urls ---------------- */

    fun streamUrl(t: Track): String =
        if (t.streamUrl?.startsWith("http") == true) t.streamUrl
        else BASE + (t.streamUrl ?: "/api/tracks/${t.id}/stream")

    fun coverUrl(t: Track): String? =
        if (!t.hasCover) null
        else BASE + "/api/tracks/${t.id}/cover" + (t.coverV?.let { "?v=$it" } ?: "")

    fun avatarUrl(username: String, v: Long = 0L): String =
        BASE + "/api/u/${java.net.URLEncoder.encode(username, "UTF-8")}/avatar" + if (v > 0) "?v=$v" else ""

    /* ---------------- auth ---------------- */

    suspend fun me(): User? = runCatching { obj("/api/me").toUser() }.getOrNull()

    suspend fun phoneStart(phone: String) { obj("/api/auth/phone/start", "POST", jsonBody(JSONObject().put("phone", phone))) }

    suspend fun phoneVerify(phone: String, code: String): User? =
        obj("/api/auth/phone/verify", "POST", jsonBody(JSONObject().put("phone", phone).put("code", code))).toUser()

    suspend fun login(email: String, password: String): User? =
        obj("/api/auth/login", "POST", jsonBody(JSONObject().put("email", email).put("password", password))).toUser()

    suspend fun register(email: String, password: String, username: String, displayName: String): User? =
        obj(
            "/api/auth/register", "POST",
            jsonBody(JSONObject().put("email", email).put("password", password)
                .put("username", username).put("displayName", displayName))
        ).toUser()

    suspend fun logout() { runCatching { obj("/api/auth/logout", "POST") }; jar.clear() }

    suspend fun updateMe(displayName: String, username: String): User? =
        obj("/api/me", "POST", jsonBody(JSONObject().put("displayName", displayName).put("username", username))).toUser()

    suspend fun deleteMe() { obj("/api/me/delete", "POST", jsonBody(JSONObject().put("confirm", "حذف"))) }

    /* ---------------- artists ---------------- */

    suspend fun artistPage(username: String): Triple<Artist?, List<Track>, List<Playlist>> {
        val o = obj("/api/u/${java.net.URLEncoder.encode(username, "UTF-8")}")
        val u = o.optJSONObject("user")?.toArtist()
        val tracks = o.optJSONArray("tracks").tracks()
        val pls = o.optJSONArray("playlists")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                a.optJSONObject(i)?.let {
                    Playlist(it.optString("id"), it.optString("title"), it.optStr("cover"), it.optInt("count"))
                }
            }
        } ?: emptyList()
        return Triple(u, tracks, pls)
    }

    suspend fun follow(username: String): Pair<Boolean, Int> {
        val o = obj("/api/u/${java.net.URLEncoder.encode(username, "UTF-8")}/follow", "POST")
        return o.optBoolean("following") to o.optInt("followers")
    }

    suspend fun following(): List<Artist> = obj("/api/following").optJSONArray("artists").artists()

    /* ---------------- playlists ---------------- */

    suspend fun playlists(): List<Playlist> {
        val a = obj("/api/playlists").optJSONArray("playlists") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let {
                Playlist(it.optString("id"), it.optString("title"), it.optStr("cover"), it.optInt("count"))
            }
        }
    }

    suspend fun playlist(id: String): Playlist? {
        val p = obj("/api/playlists/$id").optJSONObject("playlist") ?: return null
        val owner = p.optJSONObject("owner")
        return Playlist(
            id = p.optString("id"), title = p.optString("title"), cover = p.optStr("cover"),
            count = p.optInt("count"), ownerUsername = owner?.optStr("username"),
            ownerDisplayName = owner?.optStr("displayName"), tracks = p.optJSONArray("tracks").tracks(),
        )
    }

    suspend fun createPlaylist(title: String): Playlist? {
        val o = obj("/api/playlists", "POST", jsonBody(JSONObject().put("title", title)))
        val p = o.optJSONObject("playlist") ?: return null
        return Playlist(p.optString("id"), p.optString("title"), p.optStr("cover"), p.optInt("count"))
    }

    suspend fun deletePlaylist(id: String) { obj("/api/playlists/$id", "DELETE") }

    suspend fun addToPlaylist(playlistId: String, trackId: String) {
        obj("/api/playlists/$playlistId/tracks", "POST", jsonBody(JSONObject().put("trackId", trackId)))
    }

    suspend fun removeFromPlaylist(playlistId: String, trackId: String) {
        obj("/api/playlists/$playlistId/tracks/$trackId", "DELETE")
    }

    /* ---------------- crews ---------------- */

    suspend fun crews(): List<Crew> {
        val a = obj("/api/crews").optJSONArray("crews") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { Crew(it.optString("id"), it.optString("title"), it.optInt("members")) }
        }
    }

    suspend fun crew(id: String): Crew? {
        val c = obj("/api/crews/$id").optJSONObject("crew") ?: return null
        return Crew(c.optString("id"), c.optString("title"), c.optInt("members"), c.optJSONArray("tracks").tracks())
    }

    suspend fun joinCrew(id: String) { runCatching { obj("/api/crews/$id/join", "POST") } }

    suspend fun vote(crewId: String, trackId: String): Pair<Int, Boolean> {
        val o = obj("/api/crews/$crewId/tracks/$trackId/vote", "POST")
        return o.optInt("votes") to o.optBoolean("voted")
    }

    /* ---------------- radio ---------------- */

    suspend fun radio(mode: String = "egypt"): RadioState {
        val o = obj("/api/radio?mode=$mode")
        val q = o.optJSONArray("queue")?.let { a ->
            (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.toTrack() }
        } ?: emptyList()
        return RadioState(
            mode = o.optString("mode", mode), live = o.optBoolean("live", true),
            serverNow = o.optLong("serverNow"), epoch = o.optLong("epoch"),
            totalMs = o.optLong("totalMs"), offsetMs = o.optLong("offsetMs"),
            slotMs = o.optLong("slotMs", 180_000L),
            track = o.optJSONObject("track")?.toTrack(),
            next = o.optJSONObject("next")?.toTrack(), queue = q,
        )
    }

    /* ---------------- verification ---------------- */

    suspend fun verifyStatus(): Pair<Boolean, String?> {
        val o = obj("/api/verify/status")
        return o.optBoolean("verified") to o.optJSONObject("request")?.optStr("status")
    }

    suspend fun verifyRequest(note: String) {
        obj("/api/verify/request", "POST", jsonBody(JSONObject().put("note", note)))
    }

    /* ---------------- upload ---------------- */

    /**
     * Multipart upload: the API accepts audio + title + artist + cover in one request.
     * Runs on IO with a progress callback so the screen can show a real bar.
     */
    suspend fun uploadTrack(
        audio: File,
        title: String,
        artist: String,
        cover: File?,
        onProgress: (Float) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val mime = when (audio.extension.lowercase()) {
            "mp3" -> "audio/mpeg"; "m4a", "aac" -> "audio/mp4"; "wav" -> "audio/wav"
            "ogg", "opus" -> "audio/ogg"; "flac" -> "audio/flac"; else -> "application/octet-stream"
        }
        val mb = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("title", title)
            .addFormDataPart("artist", artist)
            .addFormDataPart("audio", audio.name, ProgressBody(audio, mime.toMediaType(), onProgress))
        if (cover != null) mb.addFormDataPart("cover", cover.name, cover.asRequestBody("image/*".toMediaType()))
        val req = Request.Builder().url(BASE + "/api/tracks").post(mb.build()).build()
        val res = try { client.newCall(req).execute() } catch (e: IOException) { throw ApiError.Network(e.message ?: "network") }
        res.use { r ->
            val text = runCatching { r.body?.string().orEmpty() }.getOrDefault("")
            if (!r.isSuccessful) {
                val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()?.takeIf { it.isNotBlank() }
                throw ApiError.Server(r.code, msg ?: "الرفع فشل")
            }
        }
        true
    }

    suspend fun uploadAvatar(image: File): Boolean = withContext(Dispatchers.IO) {
        val mb = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("image", image.name, image.asRequestBody("image/*".toMediaType()))
        val req = Request.Builder().url(BASE + "/api/me/avatar").post(mb.build()).build()
        val res = try { client.newCall(req).execute() } catch (e: IOException) { throw ApiError.Network(e.message ?: "network") }
        res.use { it.isSuccessful }
    }
}

/** Wraps a file so OkHttp reports upload progress without buffering the whole file. */
private class ProgressBody(
    private val file: File,
    private val type: okhttp3.MediaType,
    private val onProgress: (Float) -> Unit,
) : RequestBody() {
    override fun contentType() = type
    override fun contentLength() = file.length()
    override fun writeTo(sink: okio.BufferedSink) {
        val total = file.length().coerceAtLeast(1)
        var written = 0L
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                sink.write(buf, 0, n)
                written += n
                onProgress((written.toFloat() / total).coerceIn(0f, 1f))
            }
        }
    }
}
