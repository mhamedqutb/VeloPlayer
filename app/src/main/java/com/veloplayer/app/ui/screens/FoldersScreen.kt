package com.veloplayer.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.veloplayer.app.R
import com.veloplayer.app.data.LocalVideo
import com.veloplayer.app.data.MediaScanner
import com.veloplayer.app.data.VideoFolder
import com.veloplayer.app.ui.components.AssignLabelDialog
import com.veloplayer.app.ui.components.BrandHeader
import com.veloplayer.app.ui.components.VideoInfoDialog
import com.veloplayer.app.ui.components.VideoListRow
import com.veloplayer.app.ui.theme.ElectricCyan
import com.veloplayer.app.ui.theme.ObsidianBg
import com.veloplayer.app.ui.theme.ObsidianCard
import com.veloplayer.app.ui.theme.ObsidianElevated
import com.veloplayer.app.ui.theme.SubtleBorder
import com.veloplayer.app.ui.theme.TextPrimary
import com.veloplayer.app.ui.theme.TextSecondary
import com.veloplayer.app.util.FormatUtils

@Composable
fun FoldersScreen(
    videos: List<LocalVideo>,
    favorites: Set<String>,
    privateIds: Set<String>,
    positions: Map<String, Long>,
    viewCounts: Map<String, Int>,
    labels: List<String>,
    videoLabels: Map<String, String>,
    onPlayVideo: (LocalVideo, List<LocalVideo>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAssignLabel: (String, String?) -> Unit,
    onTogglePrivate: (String) -> Unit,
    onShareVideo: (LocalVideo) -> Unit
) {
    var openFolder by remember { mutableStateOf<VideoFolder?>(null) }
    var labelDialogVideo by remember { mutableStateOf<LocalVideo?>(null) }
    var infoDialogVideo by remember { mutableStateOf<LocalVideo?>(null) }

    val visibleVideos = remember(videos, privateIds) { videos.filterNot { it.id in privateIds } }
    val folders = remember(visibleVideos) { MediaScanner.groupFolders(visibleVideos) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val folder = openFolder
        if (folder == null) {
            BrandHeader(
                title = stringResource(R.string.nav_folders),
                subtitle = "${folders.size} folders • ${visibleVideos.size} videos"
            )
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(folders, key = { it.bucketId }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianCard)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                            .clickable { openFolder = item }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${stringResource(R.string.videos_count, item.videoCount)} • ${FormatUtils.formatSize(item.totalSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = TextSecondary)
                    }
                }
            }
        } else {
            val folderVideos = remember(visibleVideos, folder.bucketId) {
                visibleVideos.filter { it.bucketId == folder.bucketId }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { openFolder = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = ElectricCyan)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(folder.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        stringResource(R.string.videos_count, folderVideos.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(folderVideos, key = { it.id }) { vid ->
                    VideoListRow(
                        video = vid,
                        isFavorite = vid.id in favorites,
                        isPrivate = vid.id in privateIds,
                        label = videoLabels[vid.id],
                        positionMs = positions[vid.id] ?: 0L,
                        viewCount = viewCounts[vid.id] ?: 0,
                        onClick = { onPlayVideo(vid, folderVideos) },
                        onToggleFavorite = { onToggleFavorite(vid.id) },
                        onAssignLabel = { labelDialogVideo = vid },
                        onTogglePrivate = { onTogglePrivate(vid.id) },
                        onShowInfo = { infoDialogVideo = vid },
                        onShare = { onShareVideo(vid) }
                    )
                }
            }
        }
    }

    labelDialogVideo?.let { vid ->
        AssignLabelDialog(
            labels = labels,
            currentLabel = videoLabels[vid.id],
            onSelect = { onAssignLabel(vid.id, it) },
            onDismiss = { labelDialogVideo = null }
        )
    }

    infoDialogVideo?.let { vid ->
        VideoInfoDialog(video = vid, onDismiss = { infoDialogVideo = null })
    }
}
