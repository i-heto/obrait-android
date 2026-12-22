@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.RadioState
import com.heto.obrait.net.Track
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.icons.ObraitIcons

/**
 * The shared radio. Everyone hears the same slot at the same time, so the screen shows the
 * server's own clock rather than a local guess.
 */
@Composable
fun RadioScreen(
    load: suspend () -> RadioState,
    coverUrl: (Track) -> String?,
    onBack: () -> Unit,
    onPlay: (Track) -> Unit,
    onOpenTrack: (Track) -> Unit,
) {
    val (state, retry) = rememberLoad { load() }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopAppBar(
                title = { Text("راديو مصر") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(ObraitIcons.ArrowBack, "رجوع") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }
        when (val s = state) {
            is Load.Loading -> {
                item {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        ShimmerBox(Modifier.fillMaxWidth().height(200.dp), 22)
                    }
                }
            }
            is Load.Err -> item { ErrorNotice(s.message, retry) }
            is Load.Ok -> {
                val r = s.value
                val t = r.track
                item {
                    Card(
                        Modifier.fillMaxWidth().padding(16.dp),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(ObraitIcons.Radio, null, tint = if (r.live) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text(if (r.live) "على الهوا" else "الراديو واقف", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(14.dp))
                            if (t != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Cover(coverUrl(t), t.artIndex, Modifier.size(96.dp), 16)
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                                        Text(
                                            t.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = { onPlay(t) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Icon(ObraitIcons.PlayArrow, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("اسمع مع الكل")
                                }
                            } else {
                                Text(
                                    "مفيش تراك شغال دلوقتي",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                if (r.queue.isNotEmpty()) {
                    item { SectionHeader("جاي في الراديو") }
                    items(r.queue, key = { "rq-${it.id}" }) { q -> TrackRow(q, coverUrl(q), { onOpenTrack(q) }) }
                }
            }
        }
    }
}
