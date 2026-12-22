package com.heto.obrait.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heto.obrait.player.NowPlaying
import com.heto.obrait.player.PlayerBus
import com.heto.obrait.ui.icons.ObraitIcons

/**
 * The bar that sits directly above the bottom navigation. Tap opens the track screen,
 * swipe up opens it too (Spotify's gesture).
 */
@Composable
fun MiniPlayer(
    now: NowPlaying,
    coverUrl: String?,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = now.track
    AnimatedVisibility(
        visible = track != null,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = modifier,
    ) {
        if (track == null) return@AnimatedVisibility
        val progress = if (now.durationMs > 0) now.positionMs.toFloat() / now.durationMs else 0f
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.fillMaxWidth()) {
                // thin progress line, Spotify-style
                Box(
                    Modifier.fillMaxWidth().height(2.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(track.id) {
                            detectVerticalDragGestures { _, drag ->
                                if (drag < -30f) onOpen()
                            }
                        }
                        .clickable(onClick = onOpen)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cover(coverUrl, track.artIndex, Modifier.size(44.dp), 10)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            track.artist,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FilledIconButton(
                        onClick = onToggle,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Icon(
                            if (now.playing) ObraitIcons.Pause else ObraitIcons.PlayArrow,
                            contentDescription = if (now.playing) "إيقاف مؤقت" else "تشغيل",
                        )
                    }
                }
            }
        }
    }
}
