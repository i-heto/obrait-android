@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Playlist
import com.heto.obrait.net.Track
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun PlaylistScreen(
    playlistId: String,
    mine: Boolean,
    load: suspend () -> Playlist?,
    coverUrl: (Track) -> String?,
    onBack: () -> Unit,
    onOpenTrack: (Track) -> Unit,
    onDelete: suspend () -> Unit,
) {
    val (state, retry) = rememberLoad(playlistId) { load() }
    var confirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopAppBar(
                title = { Text((state as? Load.Ok)?.value?.title ?: "قائمة") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(ObraitIcons.ArrowBack, "رجوع") } },
                actions = {
                    if (mine) IconButton(onClick = { confirm = true }) {
                        Icon(ObraitIcons.DeleteOutline, "امسح القائمة")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }
        when (val s = state) {
            is Load.Loading -> repeat(4) {
                item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp, vertical = 4.dp), 14) }
            }
            is Load.Err -> item { ErrorNotice(s.message, retry) }
            is Load.Ok -> {
                val p = s.value
                if (p == null) {
                    item { ErrorNotice("القائمة مش موجودة", retry) }
                } else if (p.tracks.isEmpty()) {
                    item {
                        Text(
                            "القائمة فاضية",
                            Modifier.padding(24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(p.tracks, key = { it.id }) { t -> TrackRow(t, coverUrl(t), { onOpenTrack(t) }) }
                }
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("تمسح القائمة؟") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    scope.launch { runCatching { onDelete() }; onBack() }
                }) { Text("امسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("سيبها") } },
        )
    }
}
