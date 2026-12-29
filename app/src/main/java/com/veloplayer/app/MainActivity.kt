package com.veloplayer.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.veloplayer.app.data.LocalVideo
import com.veloplayer.app.data.M3uChannel
import com.veloplayer.app.data.MediaScanner
import com.veloplayer.app.data.PlaybackItem
import com.veloplayer.app.data.SavedStream
import com.veloplayer.app.player.PlayerQueue
import com.veloplayer.app.ui.screens.FoldersScreen
import com.veloplayer.app.ui.screens.SpaceScreen
import com.veloplayer.app.ui.screens.StreamScreen
import com.veloplayer.app.ui.screens.VideosScreen
import com.veloplayer.app.ui.theme.ElectricCyan
import com.veloplayer.app.ui.theme.ObsidianBg
import com.veloplayer.app.ui.theme.ObsidianSurface
import com.veloplayer.app.ui.theme.TextSecondary
import com.veloplayer.app.ui.theme.VeloPlayerTheme
import com.veloplayer.app.util.StreamUtils
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val store = (application as VeloApp).store

        setContent {
            VeloPlayerTheme {
                VeloMainApp(store = store)
            }
        }
    }
}

@Composable
private fun VeloMainApp(store: com.veloplayer.app.data.VeloStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableIntStateOf(0) }
    var videos by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }

    val favorites by store.favorites.collectAsState()
    val privateIds by store.privateIds.collectAsState()
    val positions by store.positions.collectAsState()
    val viewCounts by store.viewCounts.collectAsState()
    val labels by store.labels.collectAsState()
    val videoLabels by store.videoLabels.collectAsState()
    val savedStreams by store.savedStreams.collectAsState()
    val m3uChannels by store.m3uChannels.collectAsState()
    val settings by store.settingsFlow.collectAsState()

    fun checkMediaPermission(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            }
            else -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    var hasPermission by remember { mutableStateOf(checkMediaPermission()) }

    fun refreshVideos() {
        scope.launch {
            if (checkMediaPermission()) {
                hasPermission = true
                videos = MediaScanner.scanVideos(context)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = checkMediaPermission()
        if (hasPermission) refreshVideos()
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Local Video"
            PlayerQueue.launchSingle(
                context,
                PlaybackItem(
                    id = "saf_${uri.toString().hashCode()}",
                    uri = uri.toString(),
                    title = title,
                    isOnline = false
                )
            )
        }
    }

    fun requestMediaPerm() {
        val perms = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(perms)
    }

    LaunchedEffect(Unit) {
        if (hasPermission) refreshVideos()
    }

    fun playLocalVideo(video: LocalVideo, list: List<LocalVideo>) {
        val q = list.map {
            PlaybackItem(id = it.id, uri = it.uri, title = it.title, isOnline = false)
        }
        val idx = list.indexOfFirst { it.id == video.id }.coerceAtLeast(0)
        PlayerQueue.launch(context, q, idx)
    }

    fun playStream(stream: SavedStream) {
        PlayerQueue.launchSingle(
            context,
            PlaybackItem(
                id = "stream_${stream.url.hashCode()}",
                uri = stream.url,
                title = stream.title,
                isOnline = true,
                headers = stream.toHeadersMap(),
                isLiveHint = stream.isLiveLikely
            )
        )
    }

    fun playChannel(channel: M3uChannel, list: List<M3uChannel>) {
        val q = list.map {
            PlaybackItem(
                id = "ch_${it.url.hashCode()}",
                uri = it.url,
                title = it.name,
                isOnline = true,
                headers = it.toHeadersMap(),
                isLiveHint = true
            )
        }
        val idx = list.indexOfFirst { it.id == channel.id }.coerceAtLeast(0)
        PlayerQueue.launch(context, q, idx)
    }

    fun shareVideo(video: LocalVideo) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = video.mimeType.ifBlank { "video/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(video.uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, video.title))
    }

    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            NavigationBar(containerColor = ObsidianSurface) {
                val tabs = listOf(
                    Triple(0, R.string.nav_videos, Icons.Default.PlayCircle),
                    Triple(1, R.string.nav_folders, Icons.Default.Folder),
                    Triple(2, R.string.nav_stream, Icons.Default.LiveTv),
                    Triple(3, R.string.nav_space, Icons.Default.Shield)
                )
                tabs.forEach { (idx, labelRes, icon) ->
                    NavigationBarItem(
                        selected = currentTab == idx,
                        onClick = { currentTab = idx },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(stringResource(labelRes), maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ObsidianBg,
                            selectedTextColor = ElectricCyan,
                            indicatorColor = ElectricCyan,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentTab) {
                0 -> VideosScreen(
                    videos = videos,
                    hasPermission = hasPermission,
                    isGridView = settings.isGridView,
                    favorites = favorites,
                    privateIds = privateIds,
                    positions = positions,
                    viewCounts = viewCounts,
                    labels = labels,
                    videoLabels = videoLabels,
                    onRequestPermission = { requestMediaPerm() },
                    onPickFile = { filePickerLauncher.launch(arrayOf("video/*")) },
                    onRefresh = { refreshVideos() },
                    onToggleGrid = { store.updateSettings { it.copy(isGridView = !it.isGridView) } },
                    onPlayVideo = { v, list -> playLocalVideo(v, list) },
                    onToggleFavorite = { store.toggleFavorite(it) },
                    onAssignLabel = { id, lbl -> store.assignLabel(id, lbl) },
                    onTogglePrivate = { store.togglePrivate(it) },
                    onShareVideo = { shareVideo(it) }
                )
                1 -> FoldersScreen(
                    videos = videos,
                    favorites = favorites,
                    privateIds = privateIds,
                    positions = positions,
                    viewCounts = viewCounts,
                    labels = labels,
                    videoLabels = videoLabels,
                    onPlayVideo = { v, list -> playLocalVideo(v, list) },
                    onToggleFavorite = { store.toggleFavorite(it) },
                    onAssignLabel = { id, lbl -> store.assignLabel(id, lbl) },
                    onTogglePrivate = { store.togglePrivate(it) },
                    onShareVideo = { shareVideo(it) }
                )
                2 -> StreamScreen(
                    savedStreams = savedStreams,
                    m3uChannels = m3uChannels,
                    onPlayStream = { playStream(it) },
                    onSaveStream = { store.upsertStream(it) },
                    onToggleFavorite = { store.toggleStreamFavorite(it) },
                    onDeleteStream = { store.deleteStream(it) },
                    onSaveM3uChannels = { store.saveM3uChannels(it) },
                    onClearM3uChannels = { store.clearM3uChannels() },
                    onPlayChannel = { ch, list -> playChannel(ch, list) }
                )
                3 -> SpaceScreen(
                    videos = videos,
                    favorites = favorites,
                    privateIds = privateIds,
                    positions = positions,
                    viewCounts = viewCounts,
                    labels = labels,
                    videoLabels = videoLabels,
                    settings = settings,
                    hasPin = store.hasPin(),
                    onSetPin = { store.setPin(it) },
                    onVerifyPin = { store.verifyPin(it) },
                    onAddLabel = { store.addLabel(it) },
                    onDeleteLabel = { store.deleteLabel(it) },
                    onUpdateSettings = { store.updateSettings(it) },
                    onPlayVideo = { v, list -> playLocalVideo(v, list) },
                    onToggleFavorite = { store.toggleFavorite(it) },
                    onAssignLabel = { id, lbl -> store.assignLabel(id, lbl) },
                    onTogglePrivate = { store.togglePrivate(it) },
                    onShareVideo = { shareVideo(it) }
                )
            }
        }
    }
}
