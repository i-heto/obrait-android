@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.friendly
import com.heto.obrait.ui.components.Cover
import kotlinx.coroutines.launch
import java.io.File
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun UploadScreen(
    signedIn: Boolean,
    verified: Boolean,
    pickAudio: () -> Unit,
    pickCover: () -> Unit,
    audioFile: File?,
    coverFile: File?,
    onUpload: suspend (File, String, String, File?, (Float) -> Unit) -> Unit,
    onSignIn: () -> Unit,
    onDone: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(audioFile) {
        if (audioFile != null && title.isBlank()) {
            title = audioFile.nameWithoutExtension.replace('_', ' ').trim()
        }
    }

    if (!signedIn) {
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(ObraitIcons.Upload, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text("سجل دخول عشان ترفع", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onSignIn, shape = RoundedCornerShape(50)) { Text("تسجيل الدخول") }
        }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("ارفع تراك", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "التراك بتاعك، اسمك، والغلاف. اللي ترفعه انت المسؤول عنه.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        // Audio picker
        OutlinedCard(
            onClick = pickAudio,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(ObraitIcons.AudioFile, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(audioFile?.name ?: "اختار ملف صوتي", style = MaterialTheme.typography.titleMedium)
                    if (audioFile != null) {
                        Text(
                            "%.1f ميجا".format(audioFile.length() / 1048576.0),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cover(coverFile?.let { "file://${it.absolutePath}" }, 2, Modifier.size(72.dp), 14)
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = pickCover, shape = RoundedCornerShape(50)) {
                Icon(ObraitIcons.Image, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (coverFile == null) "ضيف غلاف" else "غيّر الغلاف")
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = title, onValueChange = { title = it },
            label = { Text("اسم التراك") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = artist, onValueChange = { artist = it },
            label = { Text("اسم الفنان") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        )

        if (!verified) {
            Spacer(Modifier.height(12.dp))
            Text(
                "لسه متوثقتش — التراك هيتنشر باسمك عادي، والتوثيق بيتعمل من السايت.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        if (ok) {
            Spacer(Modifier.height(12.dp))
            Text("تم الرفع ✓", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(20.dp))
        if (busy) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text("${(progress * 100).toInt()}٪", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(12.dp))
        }
        Button(
            onClick = {
                val f = audioFile
                if (f == null) { error = "اختار ملف صوتي الأول"; return@Button }
                if (title.isBlank() || artist.isBlank()) { error = "اسم التراك واسم الفنان مطلوبين"; return@Button }
                scope.launch {
                    busy = true; error = null; ok = false; progress = 0f
                    try {
                        onUpload(f, title.trim(), artist.trim(), coverFile) { progress = it }
                        ok = true; progress = 1f
                        title = ""; artist = ""
                        onDone()
                    } catch (e: Throwable) {
                        error = e.friendly()
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(50),
        ) { Text(if (busy) "بيرفع…" else "ارفع") }

        Spacer(Modifier.height(24.dp))
        Text(
            "بتاخد وقتك — الرفع بيكمل حتى لو قفلت الشاشة.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
