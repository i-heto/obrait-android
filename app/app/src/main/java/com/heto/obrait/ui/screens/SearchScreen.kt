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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Artist
import com.heto.obrait.net.Track
import com.heto.obrait.net.friendly
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.components.*
import kotlinx.coroutines.launch
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun SearchScreen(
    search: suspend (String) -> Pair<List<Track>, List<Artist>>,
    coverUrl: (Track) -> String?,
    onBack: () -> Unit,
    onOpenTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    var q by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<Load<Pair<List<Track>, List<Artist>>>>(Load.Ok(emptyList<Track>() to emptyList<Artist>())) }
    val scope = rememberCoroutineScope()

    fun run() {
        if (q.isBlank()) return
        scope.launch {
            state = Load.Loading
            state = try { Load.Ok(search(q.trim())) } catch (e: Throwable) { Load.Err(e.friendly()) }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    placeholder = { Text("دوّر على تراك أو فنان") },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { run() }),
                )
            },
            navigationIcon = { IconButton(onClick = onBack) { Icon(ObraitIcons.ArrowBack, "رجوع") } },
            actions = { IconButton(onClick = { run() }) { Icon(ObraitIcons.Search, "بحث") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )

        when (val s = state) {
            is Load.Loading -> Column(Modifier.padding(16.dp)) {
                repeat(4) {
                    ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(vertical = 4.dp), 14)
                }
            }
            is Load.Err -> ErrorNotice(s.message, onRetry = { run() })
            is Load.Ok -> {
                val (tracks, artists) = s.value
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    if (artists.isNotEmpty()) {
                        item { SectionHeader("فنانين") }
                        items(artists, key = { "sa-${it.username}" }) { a ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(a.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text("@${a.username}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onOpenArtist(a.username) }) { Text("افتح") }
                            }
                        }
                    }
                    if (tracks.isNotEmpty()) {
                        item { SectionHeader("تراكات") }
                        items(tracks, key = { "st-${it.id}" }) { t -> TrackRow(t, coverUrl(t), { onOpenTrack(t) }) }
                    }
                    if (tracks.isEmpty() && artists.isEmpty() && q.isNotBlank()) {
                        item {
                            Text(
                                "مفيش نتايج للبحث ده",
                                Modifier.padding(24.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
