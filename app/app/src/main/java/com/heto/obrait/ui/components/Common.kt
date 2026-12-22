package com.heto.obrait.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.heto.obrait.net.Track

/** Inline failure notice with a retry, shown in place of the content. Never a crash dialog. */
@Composable
fun ErrorNotice(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = onRetry, shape = RoundedCornerShape(50)) {
            Text("جرب تاني")
        }
    }
}

/** A soft pulsing block used while content loads, so screens are never blank. */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier, corner: Int = 16) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val a by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a",
    )
    Box(
        modifier
            .clip(RoundedCornerShape(corner.dp))
            .alpha(a)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
fun TrackCardSkeleton(modifier: Modifier = Modifier) {
    Column(modifier) {
        ShimmerBox(Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(10.dp))
        ShimmerBox(Modifier.fillMaxWidth(0.8f).height(14.dp), 6)
        Spacer(Modifier.height(6.dp))
        ShimmerBox(Modifier.fillMaxWidth(0.5f).height(12.dp), 6)
    }
}

@Composable
fun RowSkeleton(count: Int = 3) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) { TrackCardSkeleton(Modifier.width(150.dp)) }
    }
}

private val gradients = listOf(
    listOf(Color(0xFF2A1B4D), Color(0xFF7C5CFF)),
    listOf(Color(0xFF12303A), Color(0xFF2FA6B0)),
    listOf(Color(0xFF3A1520), Color(0xFFB0417A)),
    listOf(Color(0xFF2E2A12), Color(0xFFC99B2E)),
    listOf(Color(0xFF152A1C), Color(0xFF4FA86B)),
    listOf(Color(0xFF241C3A), Color(0xFF5B4BC4)),
)

/** Cover art with a deterministic gradient fallback, so a coverless track still looks designed. */
@Composable
fun Cover(
    url: String?,
    seed: Int,
    modifier: Modifier = Modifier,
    corner: Int = 16,
) {
    val g = gradients[seed.coerceIn(0, gradients.lastIndex)]
    Box(
        modifier
            .clip(RoundedCornerShape(corner.dp))
            .background(Brush.linearGradient(g)),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(g)
                )
            )
        }
    }
}

fun fmtPlays(n: Int): String = when {
    n >= 1_000_000 -> "%.1fم".format(n / 1_000_000.0)
    n >= 1_000 -> "%.1fألف".format(n / 1_000.0)
    else -> "$n"
}

fun fmtTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

/** The track card: big cover, title, artist, listen count in the artist line. */
@Composable
fun TrackCard(
    track: Track,
    coverUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Int = 156,
) {
    Column(
        modifier
            .width(width.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Cover(coverUrl, track.artIndex, Modifier.fillMaxWidth().aspectRatio(1f), 18)
        Spacer(Modifier.height(10.dp))
        Text(
            track.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${track.artist} · ${fmtPlays(track.plays)} استماع",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Compact list row used in library, search results, playlists and crews. */
@Composable
fun TrackRow(
    track: Track,
    coverUrl: String?,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(coverUrl, track.artIndex, Modifier.size(52.dp), 12)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${track.artist} · ${fmtPlays(track.plays)} استماع",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun SectionHeader(title: String, action: (() -> Unit)? = null, actionLabel: String = "الكل") {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = action) { Text(actionLabel) }
    }
}
