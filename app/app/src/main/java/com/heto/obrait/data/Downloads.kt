package com.heto.obrait.data

import android.content.Context
import com.heto.obrait.net.Api
import com.heto.obrait.net.ApiError
import com.heto.obrait.net.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline cache. Bounded twice over: at most MAX_PARALLEL downloads at once, and the
 * cache is trimmed oldest-first past MAX_BYTES. Nothing here talks to Telegram - the
 * bytes come from the API stream endpoint, same as online playback.
 */
class Downloads(private val context: Context, private val api: Api) {

    companion object {
        private const val MAX_PARALLEL = 2
        private const val MAX_BYTES = 600L * 1024 * 1024 // 600 MB
    }

    private val gate = Semaphore(MAX_PARALLEL)
    private val dir: File get() = File(context.filesDir, "audio").apply { mkdirs() }

    fun fileFor(trackId: String): File = File(dir, "$trackId.audio")

    fun isDownloaded(trackId: String): Boolean = fileFor(trackId).let { it.exists() && it.length() > 0 }

    fun downloadedIds(): Set<String> =
        dir.listFiles()?.filter { it.length() > 0 }?.map { it.name.substringBefore('.') }?.toSet() ?: emptySet()

    fun sizeBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0L

    /** Downloads one track. Returns the local file, or null when it could not be saved. */
    suspend fun download(track: Track): File? = gate.withPermit {
        withContext(Dispatchers.IO) {
            val target = fileFor(track.id)
            if (target.exists() && target.length() > 0) return@withContext target
            val tmp = File(dir, "${track.id}.part")
            try {
                val req = okhttp3.Request.Builder().url(api.streamUrl(track)).get().build()
                val res = api.httpClient().newCall(req).execute()
                res.use { r ->
                    if (!r.isSuccessful) throw ApiError.Server(r.code, "التحميل فشل")
                    val body = r.body ?: throw ApiError.Server(r.code, "الملف فاضي")
                    tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                if (tmp.length() <= 0) { tmp.delete(); return@withContext null }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) { tmp.delete(); return@withContext null }
                trim()
                target
            } catch (e: Exception) {
                tmp.delete()
                null
            }
        }
    }

    fun delete(trackId: String) { fileFor(trackId).delete() }

    fun clearAll() { dir.listFiles()?.forEach { it.delete() } }

    /** Drops the oldest files until the cache is back under budget. */
    private fun trim() {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        for (f in files) {
            if (total <= MAX_BYTES) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }
}
