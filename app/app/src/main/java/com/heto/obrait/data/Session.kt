package com.heto.obrait.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.heto.obrait.net.Api
import com.heto.obrait.net.Track
import com.heto.obrait.net.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** App-wide state: who is signed in, what is playing, what is downloaded. */
class Session(app: Application) : AndroidViewModel(app) {

    val api = Api(app)
    val downloads = Downloads(app, api)

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    /** null until the first /api/me settles, so we never flash a login screen at a signed-in user. */
    private val _booted = MutableStateFlow(false)
    val booted: StateFlow<Boolean> = _booted.asStateFlow()

    private val _offline = MutableStateFlow(false)
    val offline: StateFlow<Boolean> = _offline.asStateFlow()

    private val _downloads = MutableStateFlow<Set<String>>(emptySet())
    val downloadedIds: StateFlow<Set<String>> = _downloads.asStateFlow()

    init {
        refreshDownloads()
        viewModelScope.launch {
            _user.value = runCatching { api.me() }.getOrNull()
            _booted.value = true
        }
    }

    fun refreshDownloads() { _downloads.value = downloads.downloadedIds() }

    suspend fun checkHealth() {
        _offline.value = !api.health()
    }

    fun setUser(u: User?) { _user.value = u }

    fun logout() = viewModelScope.launch {
        runCatching { api.logout() }
        _user.value = null
    }

    fun download(track: Track, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
        val f = downloads.download(track)
        refreshDownloads()
        onDone(f != null)
    }

    fun removeDownload(track: Track) {
        downloads.delete(track.id)
        refreshDownloads()
    }
}
