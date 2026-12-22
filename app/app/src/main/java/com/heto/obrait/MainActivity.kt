package com.heto.obrait

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.viewModels
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.withContext
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.heto.obrait.data.Session
import com.heto.obrait.net.Track
import com.heto.obrait.player.PlayerBus
import com.heto.obrait.ui.components.MiniPlayer
import com.heto.obrait.ui.screens.*
import com.heto.obrait.ui.theme.ObraitTheme
import kotlinx.coroutines.launch
import com.heto.obrait.ui.icons.ObraitIcons

/** What is stacked on top of the tabs. */
sealed interface Overlay {
    data object None : Overlay
    data class TrackDetail(val track: Track) : Overlay
    data class ArtistPage(val username: String) : Overlay
    data class PlaylistPage(val id: String, val mine: Boolean) : Overlay
    data class CrewPage(val id: String) : Overlay
    data object CrewList : Overlay
    data object Radio : Overlay
    data object Upload : Overlay
    data object Search : Overlay
    data object Login : Overlay
}

class MainActivity : ComponentActivity() {
    private val session: Session by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ObraitTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ObraitRoot(session)
                }
            }
        }
    }
}

@Composable
fun ObraitRoot(session: Session) {
    val user by session.user.collectAsState()
    val booted by session.booted.collectAsState()
    val downloaded by session.downloadedIds.collectAsState()
    val now by PlayerBus.state.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<Overlay>(Overlay.None) }
    var likedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var cacheBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(downloaded) { cacheBytes = session.downloads.sizeBytes() }

    val cover: (Track) -> String? = { t -> session.api.coverUrl(t) }

    fun openTrack(t: Track) { overlay = Overlay.TrackDetail(t) }

    /** Plays a track and records the play, the way the site does. */
    fun play(t: Track, list: List<Track> = listOf(t)) {
        PlayerBus.play(t, list, session.api.streamUrl(t))
        scope.launch { runCatching { session.api.play(t.id) } }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!booted) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Scaffold(
                bottomBar = {
                    Column {
                        MiniPlayer(
                            now = now,
                            coverUrl = now.track?.let(cover),
                            onOpen = { now.track?.let { openTrack(it) } },
                            onToggle = { PlayerBus.toggle() },
                        )
                        NavigationBar(tonalElevation = 0.dp) {
                            NavigationBarItem(
                                selected = tab == 0,
                                onClick = { tab = 0; overlay = Overlay.None },
                                icon = { Icon(ObraitIcons.Home, null) },
                                label = { Text("الرئيسية") },
                            )
                            NavigationBarItem(
                                selected = tab == 1,
                                onClick = { tab = 1; overlay = Overlay.None },
                                icon = { Icon(ObraitIcons.Explore, null) },
                                label = { Text("استكشف") },
                            )
                            NavigationBarItem(
                                selected = tab == 2,
                                onClick = { tab = 2; overlay = Overlay.None },
                                icon = { Icon(ObraitIcons.LibraryMusic, null) },
                                label = { Text("مكتبتي") },
                            )
                            NavigationBarItem(
                                selected = tab == 3,
                                onClick = { tab = 3; overlay = Overlay.None },
                                icon = { Icon(ObraitIcons.Person, null) },
                                label = { Text("حسابي") },
                            )
                        }
                    }
                },
            ) { pad ->
                Box(Modifier.fillMaxSize().padding(pad)) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tabs",
                    ) { t ->
                        when (t) {
                            0 -> HomeScreen(
                                loadFeed = { session.api.feed() },
                                loadHero = { session.api.hero()?.track },
                                loadRecs = { session.api.recs() },
                                coverUrl = cover,
                                onOpenTrack = { openTrack(it) },
                                onSearch = { overlay = Overlay.Search },
                            )
                            1 -> ExploreScreen(
                                load = { session.api.explore() },
                                coverUrl = cover,
                                onOpenTrack = { openTrack(it) },
                                onSearch = { overlay = Overlay.Search },
                            )
                            2 -> LibraryScreen(
                                signedIn = user != null,
                                loadLiked = { session.api.search(user?.username ?: "").first },
                                loadPlaylists = { session.api.playlists() },
                                downloaded = downloaded,
                                loadDownloaded = {
                                    downloaded.mapNotNull { id -> session.api.track(id) }
                                },
                                coverUrl = cover,
                                onOpenTrack = { openTrack(it) },
                                onOpenPlaylist = { overlay = Overlay.PlaylistPage(it.id, true) },
                                onCreatePlaylist = { name ->
                                    scope.launch { runCatching { session.api.createPlaylist(name) } }
                                },
                                onRemoveDownload = { session.removeDownload(it) },
                                onSignIn = { overlay = Overlay.Login },
                            )
                            else -> ProfileScreen(
                                user = user,
                                cacheBytes = cacheBytes,
                                loadFollowing = { session.api.following() },
                                loadMine = { user?.username?.let { session.api.artistPage(it).second } ?: emptyList() },
                                coverUrl = cover,
                                onSignIn = { overlay = Overlay.Login },
                                onSignOut = { session.logout() },
                                onOpenTrack = { openTrack(it) },
                                onOpenArtist = { overlay = Overlay.ArtistPage(it) },
                                onUpload = { overlay = Overlay.Upload },
                                onOpenCrews = { overlay = Overlay.CrewList },
                                onRadio = { overlay = Overlay.Radio },
                                onDeleteAccount = { scope.launch { runCatching { session.api.deleteMe() }; session.logout() } },
                            )
                        }
                    }
                }
            }
        }

        // Overlays: full-screen, slide up for detail views, fade for the rest.
        AnimatedContent(
            targetState = overlay,
            transitionSpec = {
                (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut())
            },
            label = "overlay",
        ) { o ->
            when (o) {
                is Overlay.None -> Box(Modifier.fillMaxSize())
                is Overlay.TrackDetail -> {
                    val t = o.track
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        TrackScreen(
                            track = t,
                            now = now,
                            coverUrl = cover(t),
                            isDownloaded = downloaded.contains(t.id),
                            isLiked = likedIds.contains(t.id) || t.liked,
                            signedIn = user != null,
                            loadUpNext = { session.api.upNext(t.id) },
                            onBack = { overlay = Overlay.None },
                            onPlay = { if (now.track?.id != t.id) play(t) },
                            onToggle = { PlayerBus.toggle() },
                            onNext = { PlayerBus.next() },
                            onPrevious = { PlayerBus.previous() },
                            onSeek = { PlayerBus.seekTo(it) },
                            onLike = {
                                scope.launch {
                                    runCatching { session.api.like(t.id) }.onSuccess { (liked, _) ->
                                        likedIds = if (liked) likedIds + t.id else likedIds - t.id
                                    }
                                }
                            },
                            onDownload = {
                                if (downloaded.contains(t.id)) session.removeDownload(t)
                                else session.download(t)
                            },
                            onOpenTrack = { openTrack(it) },
                            onOpenArtist = { overlay = Overlay.ArtistPage(it) },
                        )
                    }
                }
                is Overlay.ArtistPage -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ArtistScreen(
                        username = o.username,
                        load = { session.api.artistPage(o.username) },
                        coverUrl = cover,
                        onBack = { overlay = Overlay.None },
                        onOpenTrack = { openTrack(it) },
                        onOpenPlaylist = { overlay = Overlay.PlaylistPage(it.id, false) },
                        onFollow = { session.api.follow(o.username) },
                        signedIn = user != null,
                    )
                }
                is Overlay.PlaylistPage -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PlaylistScreen(
                        playlistId = o.id,
                        mine = o.mine,
                        load = { session.api.playlist(o.id) },
                        coverUrl = cover,
                        onBack = { overlay = Overlay.None },
                        onOpenTrack = { openTrack(it) },
                        onDelete = { session.api.deletePlaylist(o.id) },
                    )
                }
                is Overlay.CrewList -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CrewListScreen(
                        signedIn = user != null,
                        load = { session.api.crews() },
                        onOpen = { overlay = Overlay.CrewPage(it.id) },
                        onBack = { overlay = Overlay.None },
                        onSignIn = { overlay = Overlay.Login },
                    )
                }
                is Overlay.CrewPage -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CrewScreen(
                        crewId = o.id,
                        load = { session.api.crew(o.id) },
                        coverUrl = cover,
                        onBack = { overlay = Overlay.CrewList },
                        onOpenTrack = { openTrack(it) },
                        onVote = { t -> session.api.vote(o.id, t.id) },
                    )
                }
                is Overlay.Radio -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    RadioScreen(
                        load = { session.api.radio() },
                        coverUrl = cover,
                        onBack = { overlay = Overlay.None },
                        onPlay = { t -> play(t) },
                        onOpenTrack = { openTrack(it) },
                    )
                }
                is Overlay.Upload -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var audioFile by remember { mutableStateOf<java.io.File?>(null) }
                    var coverFile by remember { mutableStateOf<java.io.File?>(null) }
                    var pickError by remember { mutableStateOf<String?>(null) }

                    val audioLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.GetContent()
                    ) { uri ->
                        if (uri != null) {
                            scope.launch {
                                copyToCache(ctx, uri, "audio")?.let { audioFile = it }
                                    ?: run { pickError = "مش قادر أقرأ الملف ده" }
                            }
                        }
                    }
                    val coverLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.GetContent()
                    ) { uri ->
                        if (uri != null) {
                            scope.launch {
                                copyToCache(ctx, uri, "cover")?.let { coverFile = it }
                                    ?: run { pickError = "مش قادر أقرأ الصورة دي" }
                            }
                        }
                    }

                    UploadScreen(
                        signedIn = user != null,
                        verified = user?.verified ?: false,
                        pickAudio = { audioLauncher.launch("audio/*") },
                        pickCover = { coverLauncher.launch("image/*") },
                        audioFile = audioFile,
                        coverFile = coverFile,
                        onUpload = { f, title, artist, cover, progress ->
                            session.api.uploadTrack(f, title, artist, cover, progress)
                        },
                        onSignIn = { overlay = Overlay.Login },
                        onDone = { audioFile = null; coverFile = null; overlay = Overlay.None },
                    )
                    pickError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                is Overlay.Search -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SearchScreen(
                        search = { q -> session.api.search(q) },
                        coverUrl = cover,
                        onBack = { overlay = Overlay.None },
                        onOpenTrack = { openTrack(it) },
                        onOpenArtist = { overlay = Overlay.ArtistPage(it) },
                    )
                }
                is Overlay.Login -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LoginScreen(
                        onSendCode = { p -> session.api.phoneStart(p) },
                        onVerify = { p, c -> session.api.phoneVerify(p, c) },
                        onDone = { u -> session.setUser(u); overlay = Overlay.None },
                        onBack = { overlay = Overlay.None },
                    )
                }
            }
        }
    }
}

/**
 * Copies a picked content:// uri into the app cache so it can be uploaded with a real
 * filename and length. Returns null when the uri cannot be read.
 */
private suspend fun copyToCache(ctx: android.content.Context, uri: android.net.Uri, prefix: String): java.io.File? =
    withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val name = queryDisplayName(ctx, uri) ?: "$prefix-${System.currentTimeMillis()}"
            val out = java.io.File(ctx.cacheDir, "upload-$prefix-${System.currentTimeMillis()}-$name")
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { input.copyTo(it) }
            } ?: return@withContext null
            if (out.length() > 0) out else null
        } catch (e: Throwable) {
            null
        }
    }

private fun queryDisplayName(ctx: android.content.Context, uri: android.net.Uri): String? =
    runCatching {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) c.getString(i) else null
        }
    }.getOrNull()
