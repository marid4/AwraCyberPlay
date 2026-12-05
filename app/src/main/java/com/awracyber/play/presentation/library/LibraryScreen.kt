package com.awracyber.play.presentation.library

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awracyber.play.domain.model.MediaItem
import com.awracyber.play.domain.model.Playlist
import com.awracyber.play.presentation.components.CyberEmptyView
import com.awracyber.play.presentation.components.CyberLoadingView
import com.awracyber.play.presentation.components.CyberMediaRow
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberPink
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary

@Composable
fun LibraryScreen(
    onOpenPlayer: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val recent by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    var hasMediaPermission by remember {
        mutableStateOf(
            requiredPermissions.take(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) 2 else 1)
                .all {
                    ContextCompat.checkSelfPermission(context, it) == PermissionChecker.PERMISSION_GRANTED
                }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val mediaGranted = result.entries
            .filter { it.key != Manifest.permission.POST_NOTIFICATIONS }
            .all { it.value }
        hasMediaPermission = mediaGranted
        if (mediaGranted) {
            viewModel.scanDeviceMedia()
        }
    }

    LaunchedEffect(hasMediaPermission) {
        if (hasMediaPermission && state.songs.isEmpty() && state.videos.isEmpty()) {
            viewModel.scanDeviceMedia()
        }
    }

    var itemForPlaylistDialog by remember { mutableStateOf<MediaItem?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Library Lokal",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Row {
                if (state.selectedTab == LibraryTab.PLAYLISTS) {
                    IconButton(onClick = { showCreatePlaylistDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Buat Playlist", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = {
                    if (hasMediaPermission) viewModel.scanDeviceMedia()
                    else permissionLauncher.launch(requiredPermissions)
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Scan Media", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            containerColor = CyberBackground,
            contentColor = NeonCyan,
            edgePadding = 12.dp
        ) {
            LibraryTab.entries.forEach { tab ->
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = {
                        Text(
                            text = tab.title,
                            color = if (state.selectedTab == tab) NeonCyan else TextSecondary,
                            fontWeight = if (state.selectedTab == tab) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        if (!hasMediaPermission && state.selectedTab in listOf(LibraryTab.SONGS, LibraryTab.VIDEOS, LibraryTab.FOLDERS)) {
            CyberEmptyView(
                title = "Izin Penyimpanan Diperlukan",
                subtitle = "Izinkan AwraCyberPlay memindai file audio dan video di perangkat Anda.",
                actionLabel = "Berikan Izin",
                onAction = { permissionLauncher.launch(requiredPermissions) }
            )
        } else if (state.isScanning) {
            CyberLoadingView("Memindai media perangkat...")
        } else {
            when (state.selectedTab) {
                LibraryTab.SONGS -> MediaListContent(
                    items = state.songs,
                    favoriteIds = favoriteIds,
                    emptyTitle = "Tidak Ada Lagu",
                    emptySubtitle = "File MP3, AAC, WAV, FLAC, M4A, atau OGG tidak ditemukan.",
                    onPlay = { item ->
                        viewModel.playItem(item, state.songs)
                        onOpenPlayer()
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToPlaylist = { itemForPlaylistDialog = it }
                )

                LibraryTab.VIDEOS -> MediaListContent(
                    items = state.videos,
                    favoriteIds = favoriteIds,
                    emptyTitle = "Tidak Ada Video",
                    emptySubtitle = "File MP4, MKV, WEBM, atau 3GP tidak ditemukan.",
                    onPlay = { item ->
                        viewModel.playItem(item, state.videos)
                        onOpenPlayer()
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToPlaylist = { itemForPlaylistDialog = it }
                )

                LibraryTab.FOLDERS -> {
                    val allLocal = state.songs + state.videos
                    val grouped = remember(allLocal) {
                        allLocal.groupBy { it.folderName ?: "Lainnya" }
                    }
                    val selectedFolder = state.selectedFolder
                    if (selectedFolder == null) {
                        if (grouped.isEmpty()) {
                            CyberEmptyView("Tidak Ada Folder", "Belum ada media lokal yang terdeteksi.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 100.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(grouped.keys.toList()) { folder ->
                                    val count = grouped[folder]?.size ?: 0
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                            .clickable { viewModel.selectFolder(folder) }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(folder, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text("$count item media", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val folderItems = grouped[selectedFolder].orEmpty()
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectFolder(null) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(selectedFolder, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            MediaListContent(
                                items = folderItems,
                                favoriteIds = favoriteIds,
                                emptyTitle = "Folder Kosong",
                                emptySubtitle = "Tidak ada item di folder ini.",
                                onPlay = { item ->
                                    viewModel.playItem(item, folderItems)
                                    onOpenPlayer()
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onAddToPlaylist = { itemForPlaylistDialog = it }
                            )
                        }
                    }
                }

                LibraryTab.FAVORITES -> MediaListContent(
                    items = favorites,
                    favoriteIds = favoriteIds,
                    emptyTitle = "Belum Ada Favorit",
                    emptySubtitle = "Ketuk ikon hati pada lagu atau video untuk menyimpannya di sini.",
                    onPlay = { item ->
                        viewModel.playItem(item, favorites)
                        onOpenPlayer()
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToPlaylist = { itemForPlaylistDialog = it }
                )

                LibraryTab.RECENT -> MediaListContent(
                    items = recent,
                    favoriteIds = favoriteIds,
                    emptyTitle = "Belum Ada Riwayat",
                    emptySubtitle = "Media yang Anda putar akan muncul otomatis di sini.",
                    onPlay = { item ->
                        viewModel.playItem(item, recent)
                        onOpenPlayer()
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToPlaylist = { itemForPlaylistDialog = it }
                )

                LibraryTab.PLAYLISTS -> {
                    val activePlaylist = state.selectedPlaylist
                    if (activePlaylist == null) {
                        if (playlists.isEmpty()) {
                            CyberEmptyView(
                                title = "Belum Ada Playlist",
                                subtitle = "Buat playlist lokal untuk mengelompokkan lagu dan video favorit.",
                                actionLabel = "Buat Playlist",
                                onAction = { showCreatePlaylistDialog = true }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 100.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(playlists, key = { it.id }) { pl ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                            .clickable { viewModel.openPlaylist(pl) }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text("${pl.itemCount} item", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        }
                                        IconButton(onClick = { playlistToRename = pl }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CyberPink)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openPlaylist(null) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(activePlaylist.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            MediaListContent(
                                items = state.selectedPlaylistItems,
                                favoriteIds = favoriteIds,
                                emptyTitle = "Playlist Kosong",
                                emptySubtitle = "Tambahkan lagu atau video dari tab Songs/Videos.",
                                onPlay = { item ->
                                    viewModel.playItem(item, state.selectedPlaylistItems)
                                    onOpenPlayer()
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onAddToPlaylist = null
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        PlaylistNameDialog(
            title = "Buat Playlist Baru",
            initialName = "",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreatePlaylistDialog = false
            }
        )
    }

    playlistToRename?.let { pl ->
        PlaylistNameDialog(
            title = "Ubah Nama Playlist",
            initialName = pl.name,
            onDismiss = { playlistToRename = null },
            onConfirm = { newName ->
                viewModel.renamePlaylist(pl.id, newName)
                playlistToRename = null
            }
        )
    }

    itemForPlaylistDialog?.let { media ->
        AlertDialog(
            onDismissRequest = { itemForPlaylistDialog = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Tambahkan ke Playlist", color = TextPrimary) },
            text = {
                if (playlists.isEmpty()) {
                    Text("Belum ada playlist. Buat playlist terlebih dahulu.", color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        playlists.forEach { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .clickable {
                                        viewModel.addToPlaylist(pl.id, media)
                                        itemForPlaylistDialog = null
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(pl.name, color = TextPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { itemForPlaylistDialog = null }) {
                    Text("Tutup", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
private fun MediaListContent(
    items: List<MediaItem>,
    favoriteIds: Set<String>,
    emptyTitle: String,
    emptySubtitle: String,
    onPlay: (MediaItem) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onAddToPlaylist: ((MediaItem) -> Unit)?
) {
    if (items.isEmpty()) {
        CyberEmptyView(emptyTitle, emptySubtitle)
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.id }) { item ->
                CyberMediaRow(
                    item = item,
                    isFavorite = item.id in favoriteIds,
                    onClick = { onPlay(item) },
                    onToggleFavorite = { onToggleFavorite(item) },
                    onAddToPlaylist = onAddToPlaylist?.let { cb -> { cb(item) } }
                )
            }
        }
    }
}

@Composable
private fun PlaylistNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Nama playlist", color = TextSecondary) }
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Simpan", color = CyberBackground, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        }
    )
}
