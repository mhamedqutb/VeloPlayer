package com.veloplayer.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.veloplayer.app.R
import com.veloplayer.app.data.M3uChannel
import com.veloplayer.app.data.SavedStream
import com.veloplayer.app.ui.components.BrandHeader
import com.veloplayer.app.ui.components.EmptyStreamBadge
import com.veloplayer.app.ui.components.FormatBadge
import com.veloplayer.app.ui.theme.ElectricCyan
import com.veloplayer.app.ui.theme.LiveCrimson
import com.veloplayer.app.ui.theme.ObsidianBg
import com.veloplayer.app.ui.theme.ObsidianCard
import com.veloplayer.app.ui.theme.ObsidianElevated
import com.veloplayer.app.ui.theme.SubtleBorder
import com.veloplayer.app.ui.theme.TextPrimary
import com.veloplayer.app.ui.theme.TextSecondary
import com.veloplayer.app.ui.theme.VividViolet
import com.veloplayer.app.util.StreamUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun StreamScreen(
    savedStreams: List<SavedStream>,
    m3uChannels: List<M3uChannel>,
    onPlayStream: (SavedStream) -> Unit,
    onSaveStream: (SavedStream) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteStream: (String) -> Unit,
    onSaveM3uChannels: (List<M3uChannel>) -> Unit,
    onClearM3uChannels: () -> Unit,
    onPlayChannel: (M3uChannel, List<M3uChannel>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var uaInput by remember { mutableStateOf("") }
    var refererInput by remember { mutableStateOf("") }
    var originInput by remember { mutableStateOf("") }
    var cookieInput by remember { mutableStateOf("") }
    var authInput by remember { mutableStateOf("") }
    var customHeadersInput by remember { mutableStateOf("") }
    var showHeaders by remember { mutableStateOf(false) }

    var m3uUrlInput by remember { mutableStateOf("") }
    var m3uLoading by remember { mutableStateOf(false) }
    var m3uStatus by remember { mutableStateOf<String?>(null) }
    var selectedGroup by remember { mutableStateOf("ALL") }
    var channelSearch by remember { mutableStateOf("") }
    var showSamples by remember { mutableStateOf(true) }

    val m3uFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                m3uLoading = true
                m3uStatus = null
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                        StreamUtils.parseM3u(content, "Local M3U")
                    }
                }
                m3uLoading = false
                parsed.onSuccess { list ->
                    if (list.isNotEmpty()) {
                        onSaveM3uChannels(list)
                        m3uStatus = context.getString(R.string.m3u_loaded, list.size)
                    } else {
                        m3uStatus = context.getString(R.string.m3u_error)
                    }
                }.onFailure {
                    m3uStatus = "${context.getString(R.string.m3u_error)}: ${it.localizedMessage}"
                }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricCyan,
        unfocusedBorderColor = SubtleBorder,
        focusedContainerColor = ObsidianBg,
        unfocusedContainerColor = ObsidianBg,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    val groups = remember(m3uChannels) {
        listOf("ALL") + m3uChannels.map { it.group }.distinct().take(25)
    }

    val filteredChannels = remember(m3uChannels, selectedGroup, channelSearch) {
        m3uChannels.filter { ch ->
            val okGroup = selectedGroup == "ALL" || ch.group == selectedGroup
            val okQuery = channelSearch.isBlank() || ch.name.contains(channelSearch, ignoreCase = true)
            okGroup && okQuery
        }
    }

    fun buildCurrentStream(): SavedStream? {
        val cleanUrl = StreamUtils.extractUrlFromText(urlInput) ?: urlInput.trim()
        if (cleanUrl.isBlank()) return null
        val badge = StreamUtils.detectFormatBadge(cleanUrl)
        return SavedStream(
            id = UUID.randomUUID().toString(),
            title = titleInput.trim().ifBlank { StreamUtils.inferTitleFromUrl(cleanUrl) },
            url = cleanUrl,
            userAgent = uaInput.trim(),
            referer = refererInput.trim(),
            origin = originInput.trim(),
            cookie = cookieInput.trim(),
            authorization = authInput.trim(),
            customHeadersRaw = customHeadersInput.trim(),
            formatBadge = badge,
            isLiveLikely = StreamUtils.isLikelyLive(cleanUrl)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BrandHeader(
                title = stringResource(R.string.stream_title),
                subtitle = "HLS • DASH • RTSP • RTMP • M3U8 • MP4 • MKV"
            )
        }

        // URL Launcher Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.stream_url_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan
                    )
                    if (urlInput.isNotBlank()) {
                        FormatBadge(
                            text = StreamUtils.detectFormatBadge(urlInput),
                            isLive = StreamUtils.isLikelyLive(urlInput)
                        )
                    }
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text(stringResource(R.string.stream_url_hint)) },
                    trailingIcon = {
                        if (urlInput.isNotEmpty()) {
                            IconButton(onClick = { urlInput = "" }) {
                                Icon(Icons.Default.Close, null, tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text(stringResource(R.string.stream_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                // Advanced Headers Accordion (LPlayer / IPTV compatible)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianElevated)
                        .clickable { showHeaders = !showHeaders }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.stream_headers),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        if (showHeaders) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        null,
                        tint = ElectricCyan
                    )
                }

                AnimatedVisibility(visible = showHeaders) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("User-Agent Presets", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StreamUtils.USER_AGENT_PRESETS) { (label, uaVal) ->
                                FilterChip(
                                    selected = uaInput == uaVal,
                                    onClick = { uaInput = uaVal },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VividViolet,
                                        selectedLabelColor = TextPrimary,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = uaInput,
                            onValueChange = { uaInput = it },
                            label = { Text("User-Agent") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = refererInput,
                            onValueChange = { refererInput = it },
                            label = { Text("Referer") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = originInput,
                            onValueChange = { originInput = it },
                            label = { Text("Origin") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = cookieInput,
                            onValueChange = { cookieInput = it },
                            label = { Text("Cookie") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = authInput,
                            onValueChange = { authInput = it },
                            label = { Text("Authorization (Bearer …)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customHeadersInput,
                            onValueChange = { customHeadersInput = it },
                            label = { Text("Extra headers (Key: Value per line)") },
                            minLines = 2,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val s = buildCurrentStream()
                            if (s != null) {
                                if (StreamUtils.isPlaylistUrl(s.url)) {
                                    m3uUrlInput = s.url
                                    scope.launch {
                                        m3uLoading = true
                                        val res = StreamUtils.fetchTextUrl(s.url, s.userAgent)
                                        m3uLoading = false
                                        res.onSuccess {
                                            val chs = StreamUtils.parseM3u(it, s.title)
                                            onSaveM3uChannels(chs)
                                            m3uStatus = context.getString(R.string.m3u_loaded, chs.size)
                                        }.onFailure {
                                            m3uStatus = "${context.getString(R.string.m3u_error)}: ${it.localizedMessage}"
                                        }
                                    }
                                } else {
                                    onSaveStream(s)
                                    onPlayStream(s)
                                }
                            }
                        },
                        enabled = urlInput.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.stream_play_now), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            buildCurrentStream()?.let {
                                onSaveStream(it)
                                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = urlInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.BookmarkAdd, null, tint = ElectricCyan)
                    }
                }
            }
        }

        // M3U / IPTV Playlist Importer Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.PlaylistPlay, null, tint = VividViolet)
                    Text(
                        stringResource(R.string.playlists_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }
                OutlinedTextField(
                    value = m3uUrlInput,
                    onValueChange = { m3uUrlInput = it },
                    placeholder = { Text(stringResource(R.string.m3u_url_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val target = m3uUrlInput.trim()
                            if (target.isNotBlank()) {
                                scope.launch {
                                    m3uLoading = true
                                    m3uStatus = null
                                    val res = StreamUtils.fetchTextUrl(target, uaInput)
                                    m3uLoading = false
                                    res.onSuccess { body ->
                                        val parsed = StreamUtils.parseM3u(body, StreamUtils.inferTitleFromUrl(target))
                                        if (parsed.isNotEmpty()) {
                                            onSaveM3uChannels(parsed)
                                            m3uStatus = context.getString(R.string.m3u_loaded, parsed.size)
                                        } else {
                                            m3uStatus = context.getString(R.string.m3u_error)
                                        }
                                    }.onFailure {
                                        m3uStatus = "${context.getString(R.string.m3u_error)}: ${it.localizedMessage}"
                                    }
                                }
                            }
                        },
                        enabled = m3uUrlInput.isNotBlank() && !m3uLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = VividViolet, contentColor = TextPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (m3uLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                        } else {
                            Text(stringResource(R.string.import_m3u_url), maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            m3uFilePicker.launch(arrayOf("*/*"))
                        }
                    ) {
                        Icon(Icons.Default.UploadFile, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.import_m3u_file), color = TextPrimary, maxLines = 1)
                    }
                }
                if (!m3uStatus.isNullOrBlank()) {
                    Text(m3uStatus!!, style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                }
            }
        }

        // Imported M3U Channels Browser
        if (m3uChannels.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${stringResource(R.string.playlists_title)} (${filteredChannels.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan
                        )
                        IconButton(onClick = onClearM3uChannels) {
                            Icon(Icons.Default.Delete, null, tint = TextSecondary)
                        }
                    }
                    OutlinedTextField(
                        value = channelSearch,
                        onValueChange = { channelSearch = it },
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = TextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(groups) { grp ->
                            FilterChip(
                                selected = selectedGroup == grp,
                                onClick = { selectedGroup = grp },
                                label = { Text(grp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VividViolet,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ObsidianCard,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
            items(filteredChannels.take(150), key = { it.id }) { ch ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard)
                        .border(1.dp, SubtleBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable { onPlayChannel(ch, filteredChannels) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ch.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = ch.logoUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        } else {
                            Icon(Icons.Default.LiveTv, null, tint = LiveCrimson)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(ch.group, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                    }
                    FormatBadge(stringResource(R.string.live_badge), isLive = true)
                }
            }
        }

        // Saved Streams
        item {
            Text(
                stringResource(R.string.saved_streams),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (savedStreams.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStreamBadge(stringResource(R.string.no_saved_streams))
                }
            }
        } else {
            items(savedStreams, key = { it.id }) { stream ->
                SavedStreamRow(
                    stream = stream,
                    onPlay = { onPlayStream(stream) },
                    onToggleFav = { onToggleFavorite(stream.id) },
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("url", stream.url))
                        Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                    },
                    onDelete = { onDeleteStream(stream.id) }
                )
            }
        }

        // Quick Test Streams (Public Creative Commons HLS / DASH / MP4)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSamples = !showSamples }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.sample_streams),
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricCyan
                )
                Icon(
                    if (showSamples) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null,
                    tint = ElectricCyan
                )
            }
        }
        if (showSamples) {
            items(StreamUtils.SAMPLE_STREAMS, key = { it.id }) { sample ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianCard, ObsidianElevated)
                            )
                        )
                        .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                        .clickable { onPlayStream(sample) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = ElectricCyan)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sample.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sample.url, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(6.dp))
                    FormatBadge(sample.formatBadge, isLive = sample.isLiveLikely)
                }
            }
        }
    }
}

@Composable
private fun SavedStreamRow(
    stream: SavedStream,
    onPlay: () -> Unit,
    onToggleFav: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onPlay)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormatBadge(stream.formatBadge, isLive = stream.isLiveLikely)
                Text(stream.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(3.dp))
            Text(stream.url, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onToggleFav) {
            Icon(
                if (stream.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                null,
                tint = if (stream.isFavorite) LiveCrimson else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Default.ContentCopy, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}
