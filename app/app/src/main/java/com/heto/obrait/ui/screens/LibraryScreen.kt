@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Playlist
import com.heto.obrait.net.Track
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun LibraryScreen(
    signedIn: Boolean,
    loadLiked: suspend () -> List<Track>,
    loadPlaylists: suspend () -> List<Playlist>,
    downloaded: Set<String>,
    loadDownloaded: suspend () -> List<Track>,
    coverUrl: (Track) -> String?,
    onOpenTrack: (Track) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRemoveDownload: (Track) -> Unit,
    onSignIn: () -> Unit,
) {
    val (liked, retryLiked) = rememberLoad(signedIn) { if (signedIn) loadLiked() else emptyList() }
    val (pls, retryPls) = rememberLoad(signedIn) { if (signedIn) loadPlaylists() else emptyList() }
    val (dls, retryDls) = rememberLoad(downloaded.size) { loadDownloaded() }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopAppBar(
                title = { Text("مكتبتي", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }

        if (!signedIn) {
            item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "سجل دخول عشان تشوف اللي عملت له لايك وقوايمك",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = onSignIn, shape = RoundedCornerShape(50)) { Text("تسجيل الدخول") }
                }
            }
        }

        // Playlists
        item {
            SectionHeader("قوائم التشغيل", action = if (signedIn) ({ showCreate = true }) else null, actionLabel = "+ جديدة")
        }
        when (val p = pls) {
            is Load.Loading -> item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), 14) }
            is Load.Err -> item { ErrorNotice(p.message, retryPls) }
            is Load.Ok -> {
                if (p.value.isEmpty() && signedIn) {
                    item {
                        Text(
                            "لسه مفيش قوايم — اعمل واحدة وضيف فيها اللي بتحبه",
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(p.value, key = { "pl-${it.id}" }) { pl ->
                    ListRow(
                        title = pl.title,
                        subtitle = "${pl.count} تراك",
                        icon = { Icon(ObraitIcons.QueueMusic, null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = { onOpenPlaylist(pl) },
                    )
                }
            }
        }

        // Liked
        if (signedIn) {
            item { Spacer(Modifier.height(8.dp)); SectionHeader("اللي عملت له لايك") }
            when (val l = liked) {
                is Load.Loading -> item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), 14) }
                is Load.Err -> item { ErrorNotice(l.message, retryLiked) }
                is Load.Ok -> {
                    if (l.value.isEmpty()) {
                        item {
                            Text(
                                "لسه محبتش حاجة — دوس على القلب في أي تراك",
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(l.value, key = { "liked-${it.id}" }) { t ->
                        TrackRow(t, coverUrl(t), { onOpenTrack(t) })
                    }
                }
            }
        }

        // Downloads
        item { Spacer(Modifier.height(8.dp)); SectionHeader("محمل عندك") }
        when (val d = dls) {
            is Load.Loading -> item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), 14) }
            is Load.Err -> item { ErrorNotice(d.message, retryDls) }
            is Load.Ok -> {
                if (d.value.isEmpty()) {
                    item {
                        Text(
                            "مفيش تراكات محملة — نزّل أي تراك عشان يشتغل من غير نت",
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(d.value, key = { "dl-${it.id}" }) { t ->
                    TrackRow(t, coverUrl(t), { onOpenTrack(t) }) {
                        IconButton(onClick = { onRemoveDownload(t) }) {
                            Icon(ObraitIcons.DeleteOutline, "امسح التحميل")
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var text by remember { mutableStateOf(newName) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("قائمة جديدة") },
            text = {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("اسم القائمة") }, singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { if (text.isNotBlank()) { onCreatePlaylist(text.trim()); newName = ""; showCreate = false } },
                    enabled = text.isNotBlank(),
                ) { Text("اعمل") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun ListRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
