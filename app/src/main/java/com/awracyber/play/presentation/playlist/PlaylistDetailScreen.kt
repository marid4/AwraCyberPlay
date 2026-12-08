package com.awracyber.play.presentation.playlist

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.awracyber.play.domain.model.MediaItem
import com.awracyber.play.domain.model.Resource
import com.awracyber.play.presentation.components.CyberEmptyView
import com.awracyber.play.presentation.components.CyberErrorView
import com.awracyber.play.presentation.components.CyberLoadingView
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary

@Composable
fun PlaylistDetailScreen(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    viewModel: PlaylistDetailViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val playlist by viewModel.playlistItem.collectAsStateWithLifecycle()
    val tracksState by viewModel.tracksState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    val item = playlist ?: return
    val isBookmarked = item.id in favoriteIds
    val tracks = (tracksState as? Resource.Success)?.data.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBackground)
    ) {
        // Subtle ambient cover backdrop at top
        if (!item.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CyberBackground.copy(alpha = 0.65f),
                                CyberBackground.copy(alpha = 0.88f),
                                CyberBackground
                            )
                        )
                    )
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            // Top Navigation Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = {
                            if (tracks.isNotEmpty()) {
                                viewModel.playAll(tracks, shuffle = true)
                                onOpenPlayer()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = "Acak", tint = TextPrimary)
                    }
                }
            }

            // Centered Artwork + Title + Subtitle + 5 Circular Action Buttons (YouTube Music Style)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CyberSurface)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    ) {
                        if (!item.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = item.artistOrChannel.ifBlank { "YouTube Music" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (tracks.isNotEmpty()) "Daftar Putar • ${tracks.size} lagu" else "Daftar Putar & Mix",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // 5 Circular Action Buttons Row: Download | Bookmark | BIG PLAY | Share | Shuffle
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlaylistCircleAction(
                            icon = Icons.Default.Download,
                            contentDescription = "Unduh Playlist",
                            onClick = {
                                viewModel.downloadPlaylist(item)
                                Toast.makeText(context, "Mengunduh playlist di latar belakang...", Toast.LENGTH_SHORT).show()
                            }
                        )
                        PlaylistCircleAction(
                            icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Simpan Playlist",
                            tint = if (isBookmarked) NeonCyan else TextPrimary,
                            onClick = { viewModel.toggleBookmark(item) }
                        )
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(enabled = tracks.isNotEmpty()) {
                                    viewModel.playAll(tracks, shuffle = false)
                                    onOpenPlayer()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Putar Semua",
                                tint = Color.Black,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        PlaylistCircleAction(
                            icon = Icons.Default.Share,
                            contentDescription = "Bagikan",
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, item.title)
                                    putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.mediaUri}")
                                }
                                context.startActivity(Intent.createChooser(intent, "Bagikan Playlist"))
                            }
                        )
                        PlaylistCircleAction(
                            icon = Icons.Default.Shuffle,
                            contentDescription = "Putar Acak",
                            onClick = {
                                if (tracks.isNotEmpty()) {
                                    viewModel.playAll(tracks, shuffle = true)
                                    onOpenPlayer()
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }
            }

            when (val res = tracksState) {
                is Resource.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                        CyberLoadingView("Memuat daftar lagu...")
                    }
                }
                is Resource.Empty -> item {
                    CyberEmptyView(
                        title = "Daftar Kosong",
                        subtitle = "Tidak dapat memuat daftar lagu dari playlist ini.",
                        actionLabel = "Muat Ulang",
                        onAction = viewModel::refresh
                    )
                }
                is Resource.Error -> item {
                    CyberErrorView(message = res.message, onRetry = viewModel::refresh)
                }
                is Resource.Success -> {
                    items(res.data, key = { "pl_track_${it.id}" }) { track ->
                        PlaylistTrackRow(
                            track = track,
                            onClick = {
                                viewModel.playTrack(track, res.data)
                                onOpenPlayer()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistCircleAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun PlaylistTrackRow(
    track: MediaItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 42.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(CyberSurface)
        ) {
            if (!track.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val meta = buildString {
                append(track.artistOrChannel)
                if (track.durationText.isNotBlank() && track.durationText != "AUDIO" && track.durationText != "MUSIC") {
                    append(" • ")
                    append(track.durationText)
                }
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.MoreVert, contentDescription = "Opsi", tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}
