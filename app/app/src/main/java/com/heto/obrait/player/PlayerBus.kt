package com.heto.obrait.player

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.heto.obrait.net.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the UI needs to know about playback, mirrored from the ExoPlayer instance. */
data class NowPlaying(
    val track: Track? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val buffering: Boolean = false,
)

/**
 * A single bridge between the media service and Compose. The service owns the player;
 * screens only ever read this state and send commands through it.
 */
object PlayerBus {

    private val _state = MutableStateFlow(NowPlaying())
    val state: StateFlow<NowPlaying> = _state.asStateFlow()

    private var player: Player? = null
    private var queue: List<Track> = emptyList()
    private var index = -1
    private var lastTrackId: String? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()
        override fun onPlaybackStateChanged(playbackState: Int) = publish()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publish()
    }

    fun attach(p: Player) {
        player = p
        p.addListener(listener)
        publish()
    }

    fun detach() { player?.removeListener(listener); player = null }

    fun currentTrack(): Track? = _state.value.track

    fun play(track: Track, list: List<Track> = listOf(track), streamUrl: String) {
        val p = player ?: return
        val sameQueue = queue.map { it.id } == list.map { it.id }
        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        queue = list
        index = idx
        if (sameQueue && p.mediaItemCount == list.size) {
            if (p.currentMediaItemIndex != idx) p.seekToDefaultPosition(idx)
            if (lastTrackId == track.id) { p.play(); publish(); return }
        } else {
            p.setMediaItems(list.map { t ->
                MediaItem.Builder()
                    .setMediaId(t.id)
                    .setUri(streamUrlFor(t))
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(t.title)
                            .setArtist(t.artist)
                            .setArtworkUri(artUri(t))
                            .build()
                    )
                    .build()
            }, idx, 0L)
        }
        lastTrackId = track.id
        p.prepare()
        p.play()
        publish()
    }

    fun toggle() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else if (p.mediaItemCount > 0) p.play()
        publish()
    }

    fun next() { player?.seekToNextMediaItem(); publish() }
    fun previous() { player?.seekToPreviousMediaItem(); publish() }
    fun seekTo(ms: Long) { player?.seekTo(ms); publish() }
    fun pause() { player?.pause(); publish() }

    fun isPlaying(): Boolean = player?.isPlaying == true

    private fun publish() {
        val p = player ?: return
        val id = p.currentMediaItem?.mediaId
        val t = queue.firstOrNull { it.id == id } ?: _state.value.track
        _state.value = NowPlaying(
            track = t,
            playing = p.isPlaying,
            positionMs = p.currentPosition.coerceAtLeast(0),
            durationMs = p.duration.takeIf { it > 0 } ?: (t?.durationMs ?: 0L),
            buffering = p.playbackState == Player.STATE_BUFFERING,
        )
    }

    // Set by the Application so the bus can resolve URLs without a Context.
    var urlResolver: (Track) -> String = { "" }
    var artResolver: (Track) -> android.net.Uri? = { null }
    private fun streamUrlFor(t: Track) = urlResolver(t)
    private fun artUri(t: Track) = artResolver(t)
}
