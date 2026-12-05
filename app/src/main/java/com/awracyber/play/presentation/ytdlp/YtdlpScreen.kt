package com.awracyber.play.presentation.ytdlp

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
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.awracyber.play.data.remote.ytdlp.YtdlpDownloadMode
import com.awracyber.play.domain.model.MediaItem
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberPink
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
import com.awracyber.play.presentation.theme.CyberSurfaceElevated
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary
import com.awracyber.play.util.TimeFormatters

@Composable
fun YtdlpScreen(
    onOpenPlayer: () -> Unit,
    viewModel: YtdlpViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var itemToDelete by remember { mutableStateOf<MediaItem?>(null) }

    val isPlaylistOrMix = state.downloadMode == YtdlpDownloadMode.PLAYLIST || state.downloadMode == YtdlpDownloadMode.MIX

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("YTDLP Downloader", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("yt-dlp + FFmpeg Engine", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Row {
                    IconButton(onClick = viewModel::updateYtdlp, enabled = !state.isUpdatingBinary) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = "Update yt-dlp", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = viewModel::refreshDownloads) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Unduhan", tint = TextPrimary)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.urlInput,
                onValueChange = viewModel::onUrlChange,
                placeholder = { Text("Tempel URL Video, Playlist, atau Mix...", color = TextSecondary) },
                singleLine = true,
                trailingIcon = {
                    Row {
                        IconButton(onClick = {
                            runCatching { clipboard.getText()?.text }.getOrNull()?.let { viewModel.onUrlChange(it) }
                        }) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste", tint = MaterialTheme.colorScheme.primary)
                        }
                        if (state.urlInput.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onUrlChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    focusedContainerColor = CyberSurface,
                    unfocusedContainerColor = CyberSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Mode: Single / Playlist / Mix Video
        item {
            Text("Mode Unduhan", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(YtdlpDownloadMode.entries) { mode ->
                    val selected = state.downloadMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setDownloadMode(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surfaceElevated,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        // Format & Quality: Video MP4 (360p/480p/720p/1080p) or Audio MP3 (128/192/320kbps)
        item {
            Text("Format & Kualitas", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = !state.audioOnly,
                        onClick = { viewModel.setAudioOnly(false) },
                        label = { Text("Video MP4") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surfaceElevated,
                            labelColor = TextSecondary
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = state.audioOnly,
                        onClick = { viewModel.setAudioOnly(true) },
                        label = { Text("Audio MP3") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surfaceElevated,
                            labelColor = TextSecondary
                        )
                    )
                }
                if (state.audioOnly) {
                    items(listOf(128, 192, 320)) { kbps ->
                        FilterChip(
                            selected = state.selectedMp3Bitrate == kbps,
                            onClick = { viewModel.setMp3Bitrate(kbps) },
                            label = { Text("${kbps}kbps") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surfaceElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                } else {
                    items(listOf(360, 480, 720, 1080)) { q ->
                        FilterChip(
                            selected = state.selectedVideoQuality == q,
                            onClick = { viewModel.setVideoQuality(q) },
                            label = { Text("${q}p") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surfaceElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::fetchInfo,
                    enabled = !state.isFetchingInfo && state.urlInput.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPlaylistOrMix) "Muat Daftar" else "Cek Info", color = TextPrimary)
                }

                if (state.isDownloading) {
                    Button(
                        onClick = viewModel::cancelDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPink),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("Batalkan", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                } else {
                    val dlText = if (isPlaylistOrMix && state.playlistEntries.isNotEmpty()) {
                        "Download (${state.selectedEntryIds.size})"
                    } else {
                        "Download"
                    }
                    Button(
                        onClick = viewModel::startDownload,
                        enabled = state.urlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = CyberBackground)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(dlText, color = CyberBackground, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Checklist of videos in Playlist / Mix Video
        if (isPlaylistOrMix && state.playlistEntries.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Video (${state.selectedEntryIds.size}/${state.playlistEntries.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        TextButton(onClick = viewModel::selectAllEntries) {
                            Text("Pilih Semua", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = viewModel::deselectAllEntries) {
                            Text("Kosongkan", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            items(state.playlistEntries, key = { "entry_${it.index}_${it.id}" }) { entry ->
                val checked = entry.id in state.selectedEntryIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (checked) CyberSurfaceElevated else CyberSurface)
                        .border(
                            1.dp,
                            if (checked) NeonCyan.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { viewModel.toggleEntrySelection(entry.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { viewModel.toggleEntrySelection(entry.id) },
                        colors = CheckboxDefaults.colors(checkedColor = NeonCyan, checkmarkColor = CyberBackground)
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 64.dp, height = 42.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!entry.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = entry.thumbnailUrl,
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${entry.index}. ${entry.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.durationSec > 0L) {
                            Text(
                                text = TimeFormatters.formatDuration(entry.durationSec * 1000L),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        state.videoInfo?.let { info ->
            if (!isPlaylistOrMix) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!info.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = info.thumbnailUrl,
                                contentDescription = info.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 92.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(info.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${info.uploader} • ${TimeFormatters.formatDuration(info.durationSec * 1000L)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (state.isDownloading || state.statusLog.isNotBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .padding(12.dp)
                ) {
                    if (state.isDownloading) {
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(state.statusLog, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Hasil Unduhan (${state.downloads.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        if (state.downloads.isEmpty()) {
            item {
                Text(
                    text = "Belum ada file di AwraCyberPlay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            items(state.downloads, key = { it.id }) { fileItem ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.playDownloaded(fileItem)
                            onOpenPlayer()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!fileItem.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = fileItem.thumbnailUrl,
                                contentDescription = fileItem.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = if (fileItem.isVideo) Icons.Default.Videocam else Icons.Default.Audiotrack,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fileItem.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${fileItem.durationText} • ${TimeFormatters.formatFileSize(fileItem.sizeBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { itemToDelete = fileItem }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = CyberPink)
                    }
                    Icon(Icons.Default.PlayArrow, contentDescription = "Putar", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Hapus File Unduhan?", color = TextPrimary) },
            text = { Text("Hapus '${target.title}' secara permanen dari penyimpanan?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDownloaded(target)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPink)
                ) {
                    Text("Hapus", color = TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Batal", color = TextSecondary)
                }
            }
        )
    }
}
