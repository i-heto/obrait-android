@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Crew
import com.heto.obrait.net.Track
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import kotlinx.coroutines.launch
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun CrewListScreen(
    signedIn: Boolean,
    load: suspend () -> List<Crew>,
    onOpen: (Crew) -> Unit,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
) {
    val (state, retry) = rememberLoad(signedIn) { if (signedIn) load() else emptyList() }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopAppBar(
                title = { Text("شلة") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(ObraitIcons.ArrowBack, "رجوع") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }
        if (!signedIn) {
            item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("سجل دخول عشان تعمل شلة", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onSignIn, shape = androidx.compose.foundation.shape.RoundedCornerShape(50)) { Text("تسجيل الدخول") }
                }
            }
        }
        when (val s = state) {
            is Load.Loading -> repeat(3) {
                item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp, vertical = 4.dp), 14) }
            }
            is Load.Err -> item { ErrorNotice(s.message, retry) }
            is Load.Ok -> {
                if (s.value.isEmpty() && signedIn) {
                    item {
                        Text(
                            "لسه مفيش شلل — اعمل واحدة وابعت اللينك لأصحابك",
                            Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(s.value, key = { it.id }) { c ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(c.title, style = MaterialTheme.typography.titleMedium)
                            Text("${c.members} عضو", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onOpen(c) }) { Text("افتح") }
                    }
                }
            }
        }
    }
}

@Composable
fun CrewScreen(
    crewId: String,
    load: suspend () -> Crew?,
    coverUrl: (Track) -> String?,
    onBack: () -> Unit,
    onOpenTrack: (Track) -> Unit,
    onVote: suspend (Track) -> Pair<Int, Boolean>,
) {
    val (state, retry) = rememberLoad(crewId) { load() }
    var votes by remember(crewId) { mutableStateOf<Map<String, Pair<Int, Boolean>>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopAppBar(
                title = { Text((state as? Load.Ok)?.value?.title ?: "شلة") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(ObraitIcons.ArrowBack, "رجوع") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }
        when (val s = state) {
            is Load.Loading -> repeat(4) {
                item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp, vertical = 4.dp), 14) }
            }
            is Load.Err -> item { ErrorNotice(s.message, retry) }
            is Load.Ok -> {
                val c = s.value
                if (c == null) item { ErrorNotice("الشلة مش موجودة", retry) }
                else if (c.tracks.isEmpty()) {
                    item {
                        Text(
                            "الشلة فاضية — ضيفوا تراكات وصوتوا",
                            Modifier.padding(24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(c.tracks, key = { it.id }) { t ->
                        val v = votes[t.id]
                        TrackRow(t, coverUrl(t), { onOpenTrack(t) }) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        runCatching { onVote(t) }.onSuccess { r -> votes = votes + (t.id to r) }
                                    }
                                },
                            ) {
                                Icon(ObraitIcons.HowToVote, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${v?.first ?: 0}")
                            }
                        }
                    }
                }
            }
        }
    }
}
