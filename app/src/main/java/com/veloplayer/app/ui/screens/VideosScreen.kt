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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.veloplayer.app.data.SortOption
import com.veloplayer.app.ui.components.AssignLabelDialog
import com.veloplayer.app.ui.components.BrandHeader
import com.veloplayer.app.ui.components.ContinueWatchingCard
import com.veloplayer.app.ui.components.VideoGridCard
import com.veloplayer.app.ui.components.VideoInfoDialog
import com.veloplayer.app.ui.components.VideoListRow
import com.veloplayer.app.ui.theme.ElectricCyan
import com.veloplayer.app.ui.theme.ObsidianBg
import com.veloplayer.app.ui.theme.ObsidianCard
import com.veloplayer.app.ui.theme.ObsidianElevated
import com.veloplayer.app.ui.theme.SubtleBorder
import com.veloplayer.app.ui.theme.TextPrimary
import com.veloplayer.app.ui.theme.TextSecondary

@Composable
fun VideosScreen(
    videos: List<LocalVideo>,
    hasPermission: Boolean,
    isGridView: Boolean,
    favorites: Set<String>,
    privateIds: Set<String>,
    positions: Map<String, Long>,
    viewCounts: Map<String, Int>,
    labels: List<String>,
    videoLabels: Map<String, String>,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onRefresh: () -> Unit,
    onToggleGrid: () -> Unit,
    onPlayVideo: (LocalVideo, List<LocalVideo>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAssignLabel: (String, String?) -> Unit,
    onTogglePrivate: (String) -> Unit,
    onShareVideo: (LocalVideo) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedChip by remember { mutableStateOf("__ALL__") }
    var sortOption by remember { mutableStateOf(SortOption.DATE_DESC) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    var labelDialogVideo by remember { mutableStateOf<LocalVideo?>(null) }
    var infoDialogVideo by remember { mutableStateOf<LocalVideo?>(null) }

    val visibleVideos = remember(videos, privateIds) {
        videos.filterNot { it.id in privateIds }
    }

    val continueVideos = remember(visibleVideos, positions) {
        visibleVideos.filter { (positions[it.id] ?: 0L) > 2000L }.take(10)
    }

    val filteredSorted = remember(visibleVideos, searchQuery, selectedChip, sortOption, favorites, videoLabels, viewCounts) {
        val base = visibleVideos.filter { v ->
            val matchChip = when (selectedChip) {
                "__ALL__" -> true
                "__FAV__" -> v.id in favorites
                "__RECENT__" -> (positions[v.id] ?: 0L) > 0L || (viewCounts[v.id] ?: 0) > 0
                else -> videoLabels[v.id] == selectedChip
            }
            val matchQuery = if (searchQuery.isBlank()) true else {
                v.title.contains(searchQuery, ignoreCase = true) ||
                    v.folderName.contains(searchQuery, ignoreCase = true) ||
                    (videoLabels[v.id]?.contains(searchQuery, ignoreCase = true) == true)
            }
            matchChip && matchQuery
        }
        when (sortOption) {
            SortOption.DATE_DESC -> base.sortedByDescending { it.dateAddedSec }
            SortOption.NAME_ASC -> base.sortedBy { it.title.lowercase() }
            SortOption.DURATION_DESC -> base.sortedByDescending { it.durationMs }
            SortOption.SIZE_DESC -> base.sortedByDescending { it.sizeBytes }
            SortOption.VIEWS_DESC -> base.sortedByDescending { viewCounts[it.id] ?: 0 }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BrandHeader(
            title = stringResource(R.string.app_name),
            subtitle = stringResource(R.string.tagline),
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPickFile) {
                        Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.pick_file), tint = ElectricCyan)
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = TextSecondary)
                    }
                }
            }
        )

        // Search + Sort + Layout toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = TextSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, null, tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = SubtleBorder,
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(
                    onClick = { sortMenuOpen = true },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Sort, contentDescription = stringResource(R.string.sort_by), tint = TextPrimary)
                }
                DropdownMenu(
                    expanded = sortMenuOpen,
                    onDismissRequest = { sortMenuOpen = false },
                    modifier = Modifier.background(ObsidianElevated)
                ) {
                    val items = listOf(
                        SortOption.DATE_DESC to R.string.sort_date,
                        SortOption.NAME_ASC to R.string.sort_name,
                        SortOption.DURATION_DESC to R.string.sort_duration,
                        SortOption.SIZE_DESC to R.string.sort_size,
                        SortOption.VIEWS_DESC to R.string.sort_views
                    )
                    items.forEach { (opt, res) ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(res),
                                    color = if (sortOption == opt) ElectricCyan else TextPrimary
                                )
                            },
                            onClick = {
                                sortOption = opt
                                sortMenuOpen = false
                            }
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleGrid,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
            ) {
                Icon(
                    if (isGridView) Icons.Default.ViewAgenda else Icons.Default.GridView,
                    contentDescription = null,
                    tint = ElectricCyan
                )
            }
        }

        // Filter Chips (LPlayer-style smart categories & custom labels)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val baseChips = listOf(
                "__ALL__" to R.string.all,
                "__RECENT__" to R.string.recent,
                "__FAV__" to R.string.favorites
            )
            items(baseChips) { (key, res) ->
                FilterChip(
                    selected = selectedChip == key,
                    onClick = { selectedChip = key },
                    label = { Text(stringResource(res)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = ObsidianBg,
                        containerColor = ObsidianCard,
                        labelColor = TextSecondary
                    )
                )
            }
            items(labels) { label ->
                FilterChip(
                    selected = selectedChip == label,
                    onClick = { selectedChip = label },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = ObsidianBg,
                        containerColor = ObsidianCard,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        // Permission Card if not granted
        if (!hasPermission) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.perm_title), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(stringResource(R.string.perm_desc), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                    ) {
                        Text(stringResource(R.string.perm_grant))
                    }
                    OutlinedButton(onClick = onPickFile) {
                        Text(stringResource(R.string.pick_file), color = TextPrimary)
                    }
                }
            }
        }

        if (filteredSorted.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Outlined.VideoLibrary,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(52.dp)
                    )
                    Text(stringResource(R.string.no_videos_title), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        stringResource(R.string.no_videos_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onPickFile,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.pick_file))
                    }
                }
            }
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredSorted, key = { it.id }) { video ->
                    VideoGridCard(
                        video = video,
                        isFavorite = video.id in favorites,
                        isPrivate = video.id in privateIds,
                        label = videoLabels[video.id],
                        positionMs = positions[video.id] ?: 0L,
                        onClick = { onPlayVideo(video, filteredSorted) },
                        onToggleFavorite = { onToggleFavorite(video.id) },
                        onAssignLabel = { labelDialogVideo = video },
                        onTogglePrivate = { onTogglePrivate(video.id) },
                        onShowInfo = { infoDialogVideo = video },
                        onShare = { onShareVideo(video) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedChip == "__ALL__" && searchQuery.isBlank() && continueVideos.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.continue_watching),
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(continueVideos, key = { "cw_${it.id}" }) { cv ->
                                ContinueWatchingCard(
                                    video = cv,
                                    positionMs = positions[cv.id] ?: 0L,
                                    onClick = { onPlayVideo(cv, visibleVideos) }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
                items(filteredSorted, key = { it.id }) { video ->
                    VideoListRow(
                        video = video,
                        isFavorite = video.id in favorites,
                        isPrivate = video.id in privateIds,
                        label = videoLabels[video.id],
                        positionMs = positions[video.id] ?: 0L,
                        viewCount = viewCounts[video.id] ?: 0,
                        onClick = { onPlayVideo(video, filteredSorted) },
                        onToggleFavorite = { onToggleFavorite(video.id) },
                        onAssignLabel = { labelDialogVideo = video },
                        onTogglePrivate = { onTogglePrivate(video.id) },
                        onShowInfo = { infoDialogVideo = video },
                        onShare = { onShareVideo(video) }
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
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
