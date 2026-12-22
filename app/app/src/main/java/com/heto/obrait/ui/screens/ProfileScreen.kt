@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.Artist
import com.heto.obrait.net.Playlist
import com.heto.obrait.net.Track
import com.heto.obrait.net.User
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun ProfileScreen(
    user: User?,
    cacheBytes: Long,
    loadFollowing: suspend () -> List<Artist>,
    loadMine: suspend () -> List<Track>,
    coverUrl: (Track) -> String?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onOpenTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onUpload: () -> Unit,
    onOpenCrews: () -> Unit,
    onRadio: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    if (user == null) {
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(ObraitIcons.Person, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text("لسه مسجلتش دخول", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "سجل دخول عشان ترفع تراكات، تعمل لايك، وتعمل شلل",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onSignIn, shape = RoundedCornerShape(50)) { Text("تسجيل الدخول") }
        }
        return
    }

    val (following, retryFollowing) = rememberLoad(user.username) { loadFollowing() }
    val (mine, retryMine) = rememberLoad(user.username) { loadMine() }
    var confirmDelete by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopAppBar(
                title = { Text("حسابي", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(if (user.avatar) null else null, user.username.hashCode(), Modifier.size(72.dp), 36)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(user.displayName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (user.verified) {
                            Spacer(Modifier.width(4.dp))
                            Icon(ObraitIcons.Verified, "موثق", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text("@${user.username}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onUpload, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                    Icon(ObraitIcons.Upload, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("ارفع تراك")
                }
                OutlinedButton(onClick = onOpenCrews, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                    Icon(ObraitIcons.Groups, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("شلة")
                }
                OutlinedButton(onClick = onRadio, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                    Icon(ObraitIcons.Radio, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("راديو")
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)); SectionHeader("بتتابع") }
        when (val f = following) {
            is Load.Loading -> item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), 14) }
            is Load.Err -> item { ErrorNotice(f.message, retryFollowing) }
            is Load.Ok -> {
                if (f.value.isEmpty()) {
                    item {
                        Text(
                            "لسه مش بتتابع حد",
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(f.value, key = { "f-${it.username}" }) { a ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(ObraitIcons.Person, null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("@${a.username}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onOpenArtist(a.username) }) { Text("افتح") }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)); SectionHeader("تراكاتك") }
        when (val m = mine) {
            is Load.Loading -> item { ShimmerBox(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), 14) }
            is Load.Err -> item { ErrorNotice(m.message, retryMine) }
            is Load.Ok -> {
                if (m.value.isEmpty()) {
                    item {
                        Text(
                            "لسه مارفعتش حاجة",
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(m.value, key = { "mine-${it.id}" }) { t -> TrackRow(t, coverUrl(t), { onOpenTrack(t) }) }
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Text(
                "المساحة المستخدمة للتحميل: %.1f ميجا".format(cacheBytes / 1048576.0),
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("تسجيل خروج") }
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("امسح الحساب", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("تمسح الحساب؟") },
            text = { Text("ده هيمسح حسابك وكل حاجة عليه. مش هينفع نرجعه.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteAccount() }) {
                    Text("امسح", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("سيبها") } },
        )
    }
}
