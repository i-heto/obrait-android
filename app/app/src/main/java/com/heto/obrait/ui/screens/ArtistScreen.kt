@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Artist
import com.heto.obrait.net.Playlist
import com.heto.obrait.net.Track
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun ArtistScreen(
    username: String,
    load: suspend () -> Triple<Artist?, List<Track>, List<Playlist>>,
    coverUrl: (Track) -> String?,
    onBack: () -> Unit,
    onOpenTrack: (Track) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onFollow: suspend () -> Pair<Boolean, Int>,
    signedIn: Boolean,
) {
    val (state, retry) = rememberLoad(username) { load() }
    var following by remember(username) { mutableStateOf<Boolean?>(null) }
    var followers by remember(username) { mutableIntStateOf(0) }
    var followBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopAppBar(
                title = { Text("فنان") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(ObraitIcons.ArrowBack, "رجوع") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }
        when (val s = state) {
            is Load.Loading -> {
                item {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        ShimmerBox(Modifier.size(88.dp), 44)
                        Spacer(Modifier.height(12.dp))
                        ShimmerBox(Modifier.fillMaxWidth(0.5f).height(18.dp), 8)
                    }
                }
            }
            is Load.Err -> item { ErrorNotice(s.message, retry) }
            is Load.Ok -> {
                val (artist, tracks, playlists) = s.value
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Cover(null, username.hashCode(), Modifier.size(88.dp), 44)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                artist?.displayName ?: username,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            if (artist?.verified == true) {
                                Spacer(Modifier.width(4.dp))
                                Icon(ObraitIcons.Verified, "موثق", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text("@$username", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (artist != null) {
                            Text(
                                "${artist.followers} متابع · ${tracks.size} تراك",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        val isF = following ?: artist?.isFollowing ?: false
                        Button(
                            onClick = {
                                scope.launch {
                                    followBusy = true
                                    try {
                                        val (f, n) = onFollow()
                                        following = f; followers = n
                                    } catch (_: Throwable) {
                                    } finally { followBusy = false }
                                }
                            },
                            enabled = signedIn && !followBusy,
                            shape = RoundedCornerShape(50),
                            colors = if (isF) ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ) else ButtonDefaults.buttonColors(),
                        ) {
                            Text(if (!signedIn) "سجل دخول عشان تتابع" else if (isF) "بتتابع" else "متابعة")
                        }
                    }
                }
                if (playlists.isNotEmpty()) {
                    item { SectionHeader("قوايمه") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(playlists, key = { "apl-${it.id}" }) { p ->
                                AssistChip(onClick = { onOpenPlaylist(p) }, label = { Text(p.title) })
                            }
                        }
                    }
                }
                item { SectionHeader("تراكاته") }
                if (tracks.isEmpty()) {
                    item {
                        Text(
                            "مفيش تراكات لسه",
                            Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(tracks, key = { "at-${it.id}" }) { t -> TrackRow(t, coverUrl(t), { onOpenTrack(t) }) }
            }
        }
    }
}
