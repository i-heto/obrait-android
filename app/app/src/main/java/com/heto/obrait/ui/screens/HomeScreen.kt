@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Track
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun HomeScreen(
    loadFeed: suspend () -> List<Track>,
    loadHero: suspend () -> Track?,
    loadRecs: suspend () -> List<Track>,
    coverUrl: (Track) -> String?,
    onOpenTrack: (Track) -> Unit,
    onSearch: () -> Unit,
) {
    val (feed, retryFeed) = rememberLoad { loadFeed() }
    val (hero, _) = rememberLoad { loadHero() }
    val (recs, _) = rememberLoad { loadRecs() }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            TopAppBar(
                title = { Text("أوبرايت", style = MaterialTheme.typography.headlineMedium) },
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(ObraitIcons.Search, contentDescription = "بحث")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }

        // Hero: what the app wants you to hear right now.
        item {
            when (val h = hero) {
                is Load.Loading -> ShimmerBox(Modifier.fillMaxWidth().height(180.dp).padding(16.dp))
                is Load.Ok -> h.value?.let { t ->
                    HeroCard(t, coverUrl(t), onOpenTrack, h.value)
                }
                is Load.Err -> Unit // hero is optional; the feed below carries the screen
            }
        }

        when (val f = feed) {
            is Load.Loading -> item { RowSkeleton() }
            is Load.Err -> item { ErrorNotice(f.message, retryFeed) }
            is Load.Ok -> {
                if (f.value.isEmpty()) {
                    item {
                        Text(
                            "لسه مفيش تراكات — أول واحد يرفع حاجة",
                            modifier = Modifier.padding(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    item { SectionHeader("جديد على أوبرايت") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(f.value, key = { it.id }) { t ->
                                TrackCard(t, coverUrl(t), { onOpenTrack(t) })
                            }
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                    item { SectionHeader("كل اللي في الأبرايت") }
                    items(f.value, key = { "row-${it.id}" }) { t ->
                        TrackRow(t, coverUrl(t), { onOpenTrack(t) })
                    }
                }
            }
        }

        if (recs is Load.Ok && recs.value.isNotEmpty()) {
            item { Spacer(Modifier.height(12.dp)) }
            item { SectionHeader("على ذوقك") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recs.value, key = { "rec-${it.id}" }) { t ->
                        TrackCard(t, coverUrl(t), { onOpenTrack(t) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(track: Track, cover: String?, onOpen: (Track) -> Unit, hero: Track?) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        onClick = { onOpen(track) },
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(cover, track.artIndex, Modifier.size(96.dp), 16)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "دلوقتي في الأبرايت",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
