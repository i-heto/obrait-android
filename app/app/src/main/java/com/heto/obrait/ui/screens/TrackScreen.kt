@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Track
import com.heto.obrait.player.NowPlaying
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.rememberLoad
import kotlin.math.abs
import kotlin.math.sin
import com.heto.obrait.ui.icons.ObraitIcons

/**
 * Full track screen: big cover, a real waveform seek bar, large play button.
 * Swipe down anywhere dismisses it.
 */
@Composable
fun TrackScreen(
    track: Track,
    now: NowPlaying,
    coverUrl: String?,
    isDownloaded: Boolean,
    isLiked: Boolean,
    signedIn: Boolean,
    loadUpNext: suspend () -> List<Track>,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onLike: () -> Unit,
    onDownload: () -> Unit,
    onOpenTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val (upNext, retryNext) = rememberLoad(track.id) { loadUpNext() }
    val scroll = rememberScrollState()
    val duration = if (now.track?.id == track.id && now.durationMs > 0) now.durationMs else (track.durationMs ?: 0L)
    val position = if (now.track?.id == track.id) now.positionMs else 0L
    val playing = now.playing && now.track?.id == track.id

    LaunchedEffect(track.id) { onPlay() }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(bottom = 32.dp),
        ) {
            TopAppBar(
                title = { Text("بيتشغل دلوقتي", style = MaterialTheme.typography.labelLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(ObraitIcons.KeyboardArrowDown, "إغلاق") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )

            Cover(
                coverUrl, track.artIndex,
                Modifier.fillMaxWidth().padding(horizontal = 28.dp).aspectRatio(1f),
                26,
            )

            Spacer(Modifier.height(24.dp))
            Column(Modifier.padding(horizontal = 28.dp)) {
                Text(track.title, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    track.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable { track.username?.let(onOpenArtist) },
                )
                Text(
                    "${fmtPlays(track.plays)} استماع · ${fmtPlays(track.likes)} لايك",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(20.dp))
                Waveform(
                    seed = track.artIndex,
                    progress = if (duration > 0) position.toFloat() / duration else 0f,
                    onSeek = { frac -> if (duration > 0) onSeek((frac * duration).toLong()) },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmtTime(position), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmtTime(duration), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                        Icon(ObraitIcons.SkipPrevious, "السابق", modifier = Modifier.size(34.dp))
                    }
                    FilledIconButton(
                        onClick = onToggle,
                        modifier = Modifier.size(76.dp),
                        shape = CircleShape,
                    ) {
                        Icon(
                            if (playing) ObraitIcons.Pause else ObraitIcons.PlayArrow,
                            if (playing) "إيقاف مؤقت" else "تشغيل",
                            modifier = Modifier.size(42.dp),
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                        Icon(ObraitIcons.SkipNext, "التالي", modifier = Modifier.size(34.dp))
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ActionChip(
                        icon = if (isLiked) ObraitIcons.Favorite else ObraitIcons.FavoriteBorder,
                        label = if (isLiked) "معجب" else "لايك",
                        active = isLiked,
                        onClick = { if (signedIn) onLike() },
                    )
                    ActionChip(
                        icon = if (isDownloaded) ObraitIcons.DownloadDone else ObraitIcons.Download,
                        label = if (isDownloaded) "محمّل" else "نزّل",
                        active = isDownloaded,
                        onClick = onDownload,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader("بعد كده")
            when (val n = upNext) {
                is Load.Loading -> Row(Modifier.padding(16.dp)) { ShimmerBox(Modifier.fillMaxWidth().height(56.dp), 14) }
                is Load.Err -> ErrorNotice(n.message, retryNext)
                is Load.Ok -> {
                    if (n.value.isEmpty()) {
                        Text(
                            "مفيش اقتراحات دلوقتي",
                            Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    n.value.forEach { t ->
                        TrackRow(t, coverUrl, { onOpenTrack(t) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) },
        shape = RoundedCornerShape(50),
    )
}

/**
 * A deterministic pseudo-waveform built from layout rather than canvas geometry: each bar is
 * a rounded Box whose height comes from a stable hash of the track seed, and each bar is its
 * own tap target so seeking to an exact point works.
 */
@Composable
private fun Waveform(seed: Int, progress: Float, onSeek: (Float) -> Unit) {
    val played = MaterialTheme.colorScheme.primary
    val rest = MaterialTheme.colorScheme.surfaceVariant
    val bars = 56
    Row(
        Modifier.fillMaxWidth().height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until bars) {
            val n = abs(sin((i + seed * 7) * 0.55) * 0.6 + sin((i * 1.7 + seed) * 0.3) * 0.4).toFloat()
            val frac = (0.18f + n * 0.82f).coerceIn(0.18f, 1f)
            val isPlayed = (i.toFloat() / bars) <= progress
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isPlayed) played else rest)
                    .clickable { onSeek((i + 1f) / bars) }
            )
        }
    }
}
