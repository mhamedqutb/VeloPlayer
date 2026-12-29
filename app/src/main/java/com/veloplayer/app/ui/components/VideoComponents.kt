package com.veloplayer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.veloplayer.app.R
import com.veloplayer.app.data.LocalVideo
import com.veloplayer.app.ui.theme.ElectricCyan
import com.veloplayer.app.ui.theme.LiveCrimson
import com.veloplayer.app.ui.theme.ObsidianBg
import com.veloplayer.app.ui.theme.ObsidianCard
import com.veloplayer.app.ui.theme.ObsidianElevated
import com.veloplayer.app.ui.theme.SubtleBorder
import com.veloplayer.app.ui.theme.TextPrimary
import com.veloplayer.app.ui.theme.TextSecondary
import com.veloplayer.app.ui.theme.VividViolet
import com.veloplayer.app.util.FormatUtils

@Composable
fun VideoThumbnail(
    uri: String,
    durationMs: Long,
    width: Int = 0,
    height: Int = 0,
    progressFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val request = remember(uri) {
        ImageRequest.Builder(context)
            .data(uri)
            .videoFrameMillis(1500)
            .crossfade(true)
            .build()
    }
    val resBadge = FormatUtils.resolutionBadge(width, height)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle gradient scrim at bottom for readable badges
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )
        if (resBadge != null && (resBadge == "4K" || resBadge == "2K" || resBadge == "FHD" || resBadge == "HD")) {
            Text(
                text = resBadge,
                color = if (resBadge == "4K") ObsidianBg else Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        if (resBadge == "4K") ElectricCyan else Color.Black.copy(alpha = 0.65f)
                    )
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        if (durationMs > 0L) {
            Text(
                text = FormatUtils.formatDuration(durationMs),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        if (progressFraction > 0.01f) {
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter),
                color = ElectricCyan,
                trackColor = Color.White.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    video: LocalVideo,
    positionMs: Long,
    onClick: () -> Unit
) {
    val progress = if (video.durationMs > 0L) positionMs.toFloat() / video.durationMs.toFloat() else 0f
    Column(
        modifier = Modifier
            .width(178.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box {
            VideoThumbnail(
                uri = video.uri,
                durationMs = video.durationMs,
                width = video.width,
                height = video.height,
                progressFraction = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, ElectricCyan.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = video.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${FormatUtils.formatDuration(positionMs)} / ${FormatUtils.formatDuration(video.durationMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = ElectricCyan,
            maxLines = 1
        )
    }
}

@Composable
fun VideoListRow(
    video: LocalVideo,
    isFavorite: Boolean,
    isPrivate: Boolean,
    label: String?,
    positionMs: Long,
    viewCount: Int,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAssignLabel: () -> Unit,
    onTogglePrivate: () -> Unit,
    onShowInfo: () -> Unit,
    onShare: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val progress = if (video.durationMs > 0L) positionMs.toFloat() / video.durationMs.toFloat() else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, SubtleBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VideoThumbnail(
            uri = video.uri,
            durationMs = video.durationMs,
            width = video.width,
            height = video.height,
            progressFraction = progress,
            modifier = Modifier
                .width(126.dp)
                .height(74.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(FormatUtils.formatSize(video.sizeBytes))
                    append(" • ")
                    append(video.folderName)
                    if (viewCount > 0) {
                        append(" • ${viewCount}×")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!label.isNullOrBlank() || isFavorite || isPrivate) {
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!label.isNullOrBlank()) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ElectricCyan.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = LiveCrimson,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (isPrivate) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = VividViolet,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = null, tint = TextSecondary)
            }
            VideoContextMenu(
                expanded = menuOpen,
                isFavorite = isFavorite,
                isPrivate = isPrivate,
                onDismiss = { menuOpen = false },
                onToggleFavorite = onToggleFavorite,
                onAssignLabel = onAssignLabel,
                onTogglePrivate = onTogglePrivate,
                onShowInfo = onShowInfo,
                onShare = onShare
            )
        }
    }
}

@Composable
fun VideoGridCard(
    video: LocalVideo,
    isFavorite: Boolean,
    isPrivate: Boolean,
    label: String?,
    positionMs: Long,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAssignLabel: () -> Unit,
    onTogglePrivate: () -> Unit,
    onShowInfo: () -> Unit,
    onShare: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val progress = if (video.durationMs > 0L) positionMs.toFloat() / video.durationMs.toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, SubtleBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        VideoThumbnail(
            uri = video.uri,
            durationMs = video.durationMs,
            width = video.width,
            height = video.height,
            progressFraction = progress,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label ?: FormatUtils.formatSize(video.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (label != null) ElectricCyan else TextSecondary,
                    maxLines = 1
                )
            }
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                VideoContextMenu(
                    expanded = menuOpen,
                    isFavorite = isFavorite,
                    isPrivate = isPrivate,
                    onDismiss = { menuOpen = false },
                    onToggleFavorite = onToggleFavorite,
                    onAssignLabel = onAssignLabel,
                    onTogglePrivate = onTogglePrivate,
                    onShowInfo = onShowInfo,
                    onShare = onShare
                )
            }
        }
    }
}

@Composable
private fun VideoContextMenu(
    expanded: Boolean,
    isFavorite: Boolean,
    isPrivate: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAssignLabel: () -> Unit,
    onTogglePrivate: () -> Unit,
    onShowInfo: () -> Unit,
    onShare: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(ObsidianElevated)
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(if (isFavorite) R.string.remove_favorite else R.string.add_favorite)) },
            leadingIcon = {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    null,
                    tint = LiveCrimson
                )
            },
            onClick = { onDismiss(); onToggleFavorite() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.assign_tag)) },
            leadingIcon = { Icon(Icons.Outlined.Label, null, tint = ElectricCyan) },
            onClick = { onDismiss(); onAssignLabel() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(if (isPrivate) R.string.remove_private else R.string.move_private)) },
            leadingIcon = {
                Icon(
                    if (isPrivate) Icons.Outlined.LockOpen else Icons.Default.Lock,
                    null,
                    tint = VividViolet
                )
            },
            onClick = { onDismiss(); onTogglePrivate() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.video_info)) },
            leadingIcon = { Icon(Icons.Outlined.Info, null, tint = TextPrimary) },
            onClick = { onDismiss(); onShowInfo() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.share)) },
            leadingIcon = { Icon(Icons.Outlined.Share, null, tint = TextPrimary) },
            onClick = { onDismiss(); onShare() }
        )
    }
}

@Composable
fun FormatBadge(text: String, isLive: Boolean = false) {
    val bg = when {
        isLive -> LiveCrimson
        text == "HLS" || text == "DASH" -> ElectricCyan.copy(alpha = 0.2f)
        text == "RTSP" || text == "RTMP" -> VividViolet.copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val fg = when {
        isLive -> Color.White
        text == "HLS" || text == "DASH" -> ElectricCyan
        text == "RTSP" || text == "RTMP" -> Color(0xFFD6C8FF)
        else -> TextPrimary
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isLive) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun BrandHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Brush.linearGradient(listOf(ElectricCyan, VividViolet))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan,
                    maxLines = 1
                )
            }
        }
        trailing()
    }
}

@Composable
fun AssignLabelDialog(
    labels: List<String>,
    currentLabel: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text(stringResource(R.string.assign_tag), color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onSelect(null); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(R.string.disable_subtitles),
                        color = if (currentLabel == null) ElectricCyan else TextSecondary
                    )
                }
                labels.forEach { label ->
                    val selected = label == currentLabel
                    OutlinedButton(
                        onClick = { onSelect(label); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
                            contentColor = if (selected) ElectricCyan else TextPrimary
                        )
                    ) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), color = TextSecondary)
            }
        }
    )
}

@Composable
fun VideoInfoDialog(
    video: LocalVideo,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text(stringResource(R.string.video_info), color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("Name", video.displayName)
                InfoRow("Folder", video.folderName)
                InfoRow("Duration", FormatUtils.formatDuration(video.durationMs))
                InfoRow("Size", FormatUtils.formatSize(video.sizeBytes))
                if (video.width > 0 && video.height > 0) {
                    InfoRow("Resolution", "${video.width} × ${video.height}")
                }
                InfoRow("MIME", video.mimeType)
                if (video.path.isNotBlank()) {
                    InfoRow("Path", video.path)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
            ) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
}

@Composable
fun PinDialog(
    isSetup: Boolean,
    errorText: String? = null,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, null, tint = VividViolet)
                Text(stringResource(R.string.private_space), color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(if (isSetup) R.string.private_setup else R.string.private_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text("PIN (4 digits)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorText.isNullOrBlank()) {
                    Text(errorText, color = LiveCrimson, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (pin.length == 4) onSubmit(pin) },
                enabled = pin.length == 4,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
            ) {
                Text(stringResource(if (isSetup) R.string.save else R.string.private_unlock))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
fun EmptyStreamBadge(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Public, null, tint = TextSecondary, modifier = Modifier.size(32.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
