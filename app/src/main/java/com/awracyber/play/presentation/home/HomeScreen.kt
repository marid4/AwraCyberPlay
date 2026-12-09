package com.awracyber.play.presentation.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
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
import com.awracyber.play.presentation.components.CyberMediaRow
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.CyberSurfaceElevated
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary

@Composable
fun HomeScreen(
    onNavigateToSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenPlaylist: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()

    val isJoox = state.activePlatform == HomePlatform.JOOX
    val isYouTubeVideo = state.activePlatform == HomePlatform.YOUTUBE
    val isSpotify = state.activePlatform == HomePlatform.SPOTIFY
    val isAppleMusic = state.activePlatform == HomePlatform.APPLE_MUSIC
    val jooxGreen = Color(0xFF00E676)
    val ytRed = Color(0xFFFF0033)
    val spotifyGreen = Color(0xFF1DB954)
    val appleRed = Color(0xFFFA243C)

    fun playListItem(item: MediaItem, queue: List<MediaItem>) {
        if (viewModel.isPlaylistOrMix(item)) {
            viewModel.openPlaylist(item)
            onOpenPlaylist()
        } else {
            viewModel.playItem(item, queue)
            onOpenPlayer()
        }
    }

    fun playAll(queue: List<MediaItem>) {
        val first = queue.firstOrNull() ?: return
        playListItem(first, queue)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = when {
                        isJoox -> listOf(Color(0xFF0A241A), CyberBackground, CyberBackground)
                        isSpotify -> listOf(Color(0xFF082214), CyberBackground, CyberBackground)
                        isAppleMusic -> listOf(Color(0xFF260912), CyberBackground, CyberBackground)
                        isYouTubeVideo -> listOf(Color(0xFF20080C), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                        else -> listOf(MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                    }
                )
            )
    ) {
        // Top Header (YT Music / YouTube / JOOX Indonesia)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = if (isYouTubeVideo) 36.dp else 32.dp, height = if (isYouTubeVideo) 26.dp else 32.dp)
                        .clip(if (isYouTubeVideo) RoundedCornerShape(7.dp) else CircleShape)
                        .background(
                            when {
                                isJoox -> Brush.linearGradient(listOf(jooxGreen, NeonCyan))
                                isSpotify -> Brush.linearGradient(listOf(spotifyGreen, Color(0xFF169C46)))
                                isAppleMusic -> Brush.linearGradient(listOf(appleRed, Color(0xFFFF5E7E)))
                                isYouTubeVideo -> Brush.linearGradient(listOf(ytRed, Color(0xFFD50000)))
                                else -> Brush.linearGradient(listOf(ytRed, NeonPurple))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isJoox) CyberBackground else Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (state.activePlatform) {
                        HomePlatform.JOOX -> "JOOX"
                        HomePlatform.SPOTIFY -> "Spotify"
                        HomePlatform.APPLE_MUSIC -> "Apple"
                        HomePlatform.YOUTUBE -> "YouTube"
                        HomePlatform.YOUTUBE_MUSIC -> "Music"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .border(
                            1.dp,
                            (when {
                                isJoox -> jooxGreen
                                isSpotify -> spotifyGreen
                                isAppleMusic -> appleRed
                                isYouTubeVideo -> ytRed
                                else -> NeonCyan
                            }).copy(alpha = 0.55f),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    val badge = when {
                        isJoox && state.jooxLoggedIn -> "ID VIP"
                        isJoox -> "ID"
                        isSpotify && state.spotifyLoggedIn -> "PREMIUM"
                        isSpotify -> "TAMU"
                        isAppleMusic && state.appleMusicLoggedIn -> "TERHUBUNG"
                        isAppleMusic -> "TAMU"
                        state.youtubeLoggedIn -> "AKUN GOOGLE"
                        else -> "AKUN TAMU"
                    }
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isJoox -> jooxGreen
                            isSpotify -> spotifyGreen
                            isAppleMusic -> appleRed
                            isYouTubeVideo -> Color(0xFFFF6B81)
                            else -> NeonCyan
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateToSearch) {
                    Icon(Icons.Default.Search, contentDescription = "Cari", tint = TextPrimary)
                }
                IconButton(onClick = viewModel::refresh) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Muat Ulang",
                        tint = when {
                            isJoox -> jooxGreen
                            isSpotify -> spotifyGreen
                            isAppleMusic -> appleRed
                            isYouTubeVideo -> Color(0xFFFF6B81)
                            else -> NeonCyan
                        }
                    )
                }
            }
        }

        // 5-Platform Switcher Pills (YT Music | YouTube | JOOX | Spotify | Apple Music)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HomePlatform.entries) { platform ->
                val active = state.activePlatform == platform
                val accent = when (platform) {
                    HomePlatform.JOOX -> jooxGreen
                    HomePlatform.SPOTIFY -> spotifyGreen
                    HomePlatform.APPLE_MUSIC -> appleRed
                    HomePlatform.YOUTUBE -> ytRed
                    HomePlatform.YOUTUBE_MUSIC -> MaterialTheme.colorScheme.primary
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (active) accent.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                        .border(
                            1.dp,
                            if (active) accent else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { viewModel.selectPlatform(platform) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = platform.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) TextPrimary else TextSecondary,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        if (isJoox) {
            // Authentic JOOX Indonesia Search Pill Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                    .border(1.dp, jooxGreen.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onNavigateToSearch)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = jooxGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cari lagu, artis, karaoke, atau playlist JOOX...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // JOOX 5 Circular Shortcut Icons Row (Chart, Radio, Karaoke, New, Playlist)
            val shortcutIcons = listOf(
                Triple(JooxTab.CHARTS, Icons.Default.Equalizer, "Charts"),
                Triple(JooxTab.VIDEO, Icons.Default.VideoLibrary, "Video"),
                Triple(JooxTab.RADIO, Icons.Default.Radio, "Radio"),
                Triple(JooxTab.KARAOKE, Icons.Default.Mic, "Karaoke"),
                Triple(JooxTab.DISCOVER, Icons.Default.Album, "New"),
                Triple(JooxTab.PLAYLIST, Icons.Default.QueueMusic, "Playlist")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                shortcutIcons.forEach { (tab, icon, label) ->
                    val active = state.selectedJooxTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { viewModel.selectJooxTab(tab) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) jooxGreen.copy(alpha = 0.25f) else CyberSurfaceElevated
                                )
                                .border(
                                    1.5.dp,
                                    if (active) jooxGreen else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) jooxGreen else TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) jooxGreen else TextSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (val feed = state.jooxFeedState) {
                is Resource.Loading -> CyberLoadingView("Memuat JOOX Indonesia...")
                is Resource.Empty -> CyberEmptyView(
                    title = "Katalog Kosong",
                    subtitle = "Tidak ada lagu untuk kategori ini.",
                    actionLabel = "Muat Ulang",
                    onAction = viewModel::refresh
                )
                is Resource.Error -> CyberErrorView(message = feed.message, onRetry = viewModel::refresh)
                is Resource.Success -> {
                    val items = feed.data
                    val recentMusic = recentlyPlayed.filter { !it.isVideo }
                    fun rotateQueue(offset: Int): List<MediaItem> {
                        if (items.isEmpty()) return emptyList()
                        val start = offset % items.size
                        return items.drop(start) + items.take(start)
                    }

                    val topCharts = items
                    val editorsPicks = rotateQueue(2)
                    val radioStations = rotateQueue(5)
                    val newReleases = rotateQueue(7)
                    val karaokeHits = rotateQueue(10)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // JOOX Indonesia Horizontal Hero Banners
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    listOf(
                                        Triple("JOOX TOP 50 INDONESIA", "Hits Paling Banyak Diputar Hari Ini", topCharts),
                                        Triple("GALAU MALAM MINGGU", "Lagu Sedih & Akustik Indonesia", editorsPicks),
                                        Triple("KARAOKE BARENG", "Nyanyi Lagu Populer dengan Lirik", karaokeHits)
                                    )
                                ) { (tag, headline, queue) ->
                                    Box(
                                        modifier = Modifier
                                            .width(295.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF00C853).copy(alpha = 0.28f), CyberSurfaceElevated)
                                                )
                                            )
                                            .border(1.dp, jooxGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                            .clickable { playAll(queue) }
                                            .padding(16.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tag, style = MaterialTheme.typography.labelSmall, color = jooxGreen, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(headline, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 2)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(jooxGreen),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = "Putar", tint = CyberBackground)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (recentMusic.isNotEmpty()) {
                            item {
                                SquareCarouselSection(
                                    subtitle = "BARU DIPUTAR",
                                    title = "Dengarkan lagi",
                                    sectionItems = recentMusic,
                                    onPlayAll = { playAll(recentMusic) },
                                    onItemClick = { playListItem(it, recentMusic) }
                                )
                            }
                        }

                        // Kamu Mungkin Suka
                        item {
                            SquareCarouselSection(
                                subtitle = "REKOMENDASI JOOX",
                                title = "Kamu Mungkin Suka",
                                sectionItems = editorsPicks,
                                onPlayAll = { playAll(editorsPicks) },
                                onItemClick = { playListItem(it, editorsPicks) }
                            )
                        }

                        // Tangga Lagu Terpopuler JOOX
                        item {
                            SectionHeaderWithPlayAll(
                                subtitle = "TANGGA LAGU INDONESIA",
                                title = "Tangga Lagu Terpopuler JOOX",
                                onPlayAll = { playAll(topCharts) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val chartCols = topCharts.withIndex().toList().chunked(4)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(chartCols) { col ->
                                    Column(
                                        modifier = Modifier.width(305.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        col.forEach { indexed ->
                                            YtMusicQuickPickRow(
                                                item = indexed.value,
                                                rank = indexed.index + 1,
                                                onClick = { playListItem(indexed.value, topCharts) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // JOOX Circular Radio Stations
                        item {
                            SectionHeaderWithPlayAll(
                                subtitle = "STASIUN MUSIK",
                                title = "JOOX Radio",
                                onPlayAll = { playAll(radioStations) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(radioStations) { item ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(108.dp)
                                            .clickable { playListItem(item, radioStations) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(100.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.06f))
                                                .border(2.dp, jooxGreen.copy(alpha = 0.65f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!item.thumbnailUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = item.thumbnailUrl,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Default.Radio, contentDescription = null, tint = jooxGreen, modifier = Modifier.size(34.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = item.artistOrChannel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Pilihan Editor
                        item {
                            SquareCarouselSection(
                                subtitle = "KURASI JOOX",
                                title = "Pilihan Editor",
                                sectionItems = editorsPicks,
                                onPlayAll = { playAll(editorsPicks) },
                                onItemClick = { playListItem(it, editorsPicks) }
                            )
                        }

                        // Rilis Terbaru
                        item {
                            val rilisItems = items.filter { it.category.equals("Rilis Terbaru", ignoreCase = true) }.ifEmpty { newReleases }
                            SquareCarouselSection(
                                subtitle = "BARU DIRILIS",
                                title = "Rilis Terbaru",
                                sectionItems = rilisItems,
                                onPlayAll = { playAll(rilisItems) },
                                onItemClick = { playListItem(it, rilisItems) }
                            )
                        }

                        // Orkes Dangdut
                        item {
                            val dangdutItems = items.filter { it.category.equals("Orkes Dangdut", ignoreCase = true) }.ifEmpty { rotateQueue(4) }
                            SquareCarouselSection(
                                subtitle = "KOPLO & DANGDUT HITS",
                                title = "Orkes Dangdut",
                                sectionItems = dangdutItems,
                                onPlayAll = { playAll(dangdutItems) },
                                onItemClick = { playListItem(it, dangdutItems) }
                            )
                        }

                        // Karaoke Hits
                        item {
                            SquareCarouselSection(
                                subtitle = "NYANYI BARENG LIRIK",
                                title = "Karaoke Hits Indonesia",
                                sectionItems = karaokeHits,
                                onPlayAll = { playAll(karaokeHits) },
                                onItemClick = { playListItem(it, karaokeHits) }
                            )
                        }

                        // Semua Lagu JOOX ID (Unlimited)
                        item {
                            SectionHeaderWithPlayAll(
                                subtitle = "KATALOG LENGKAP",
                                title = "${state.selectedJooxTab.label} • Indonesia",
                                onPlayAll = { playAll(items) }
                            )
                        }
                        items(items, key = { "jx_all_${it.id}" }) { item ->
                            CyberMediaRow(
                                item = item,
                                isFavorite = item.id in favoriteIds,
                                onClick = { playListItem(item, items) },
                                onToggleFavorite = { viewModel.toggleFavorite(item) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
            return@Column
        }

        if (isSpotify || isAppleMusic) {
            val accent = if (isSpotify) spotifyGreen else appleRed
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSpotify) {
                    items(SpotifyTab.entries) { tab ->
                        val selected = state.selectedSpotifyTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectSpotifyTab(tab) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = spotifyGreen,
                                selectedLabelColor = CyberBackground,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = TextPrimary
                            )
                        )
                    }
                } else {
                    items(AppleMusicTab.entries) { tab ->
                        val selected = state.selectedAppleTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectAppleTab(tab) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = appleRed,
                                selectedLabelColor = Color.White,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val activeRes = if (isSpotify) state.spotifyFeedState else state.appleFeedState
            when (activeRes) {
                is Resource.Loading -> CyberLoadingView(if (isSpotify) "Memuat Spotify..." else "Memuat Apple Music...")
                is Resource.Empty -> CyberEmptyView(
                    title = "Katalog Kosong",
                    subtitle = "Tidak ada konten untuk kategori ini.",
                    actionLabel = "Muat Ulang",
                    onAction = viewModel::refresh
                )
                is Resource.Error -> CyberErrorView(message = activeRes.message, onRetry = viewModel::refresh)
                is Resource.Success -> {
                    val items = activeRes.data
                    fun sectionFor(cat: String, offset: Int): List<MediaItem> {
                        val matched = items.filter { it.category.equals(cat, ignoreCase = true) }
                        if (matched.isNotEmpty()) return matched
                        if (items.isEmpty()) return emptyList()
                        val start = offset % items.size
                        return (items.drop(start) + items.take(start)).take(16)
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        if (isSpotify) {
                            val recentMusic = recentlyPlayed.filter { !it.isVideo }.ifEmpty { items.take(12) }
                            item {
                                SquareCarouselSection(
                                    subtitle = "BARU DIPUTAR",
                                    title = "Recently Played",
                                    sectionItems = recentMusic,
                                    onPlayAll = { playAll(recentMusic) },
                                    onItemClick = { playListItem(it, recentMusic) }
                                )
                            }
                            val madeFor = sectionFor("Made For You", 2)
                            item {
                                SquareCarouselSection(
                                    subtitle = "KHUSUS UNTUKMU",
                                    title = "Made For You",
                                    sectionItems = madeFor,
                                    onPlayAll = { playAll(madeFor) },
                                    onItemClick = { playListItem(it, madeFor) }
                                )
                            }
                            val popRadio = sectionFor("Popular Radio", 4)
                            item {
                                SquareCarouselSection(
                                    subtitle = "STASIUN PILIHAN",
                                    title = "Popular Radio",
                                    sectionItems = popRadio,
                                    onPlayAll = { playAll(popRadio) },
                                    onItemClick = { playListItem(it, popRadio) }
                                )
                            }
                            val charts = sectionFor("Charts", 6)
                            item {
                                SectionHeaderWithPlayAll(
                                    subtitle = "TOP CHARTS",
                                    title = "Charts",
                                    onPlayAll = { playAll(charts) }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val chartCols = charts.withIndex().toList().chunked(4)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(chartCols) { col ->
                                        Column(
                                            modifier = Modifier.width(305.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            col.forEach { indexed ->
                                                YtMusicQuickPickRow(
                                                    item = indexed.value,
                                                    rank = indexed.index + 1,
                                                    onClick = { playListItem(indexed.value, charts) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val albums = sectionFor("Popular Albums and Singles", 8)
                            item {
                                SquareCarouselSection(
                                    subtitle = "ALBUM & SINGLE",
                                    title = "Popular Albums and Singles",
                                    sectionItems = albums,
                                    onPlayAll = { playAll(albums) },
                                    onItemClick = { playListItem(it, albums) }
                                )
                            }
                            val artists = sectionFor("Popular Artists", 10)
                            item {
                                SectionHeaderWithPlayAll(
                                    subtitle = "ARTIS POPULER",
                                    title = "Popular Artists",
                                    onPlayAll = { playAll(artists) }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(artists) { artistItem ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(108.dp)
                                                .clickable { playListItem(artistItem, artists) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(100.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.06f))
                                                    .border(2.dp, spotifyGreen.copy(alpha = 0.65f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!artistItem.thumbnailUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = artistItem.thumbnailUrl,
                                                        contentDescription = artistItem.artistOrChannel,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = spotifyGreen, modifier = Modifier.size(34.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = artistItem.artistOrChannel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            val newRel = sectionFor("New Releases For You", 12)
                            item {
                                SquareCarouselSection(
                                    subtitle = "RILIS TERBARU",
                                    title = "New Releases For You",
                                    sectionItems = newRel,
                                    onPlayAll = { playAll(newRel) },
                                    onItemClick = { playListItem(it, newRel) }
                                )
                            }
                        } else {
                            // Apple Music Home: 10 Sections
                            val appleSections = listOf(
                                Triple("BARU", "New", 0),
                                Triple("SPESIAL LIBURAN", "Nonstop Holiday Hits", 2),
                                Triple("PILIHAN TERBAIK", "Best New Songs", 4),
                                Triple("MINGGU INI", "New This Week", 6),
                                Triple("RILIS TERKINI", "Recent Releases", 8),
                                Triple("DIPERBARUI", "Updated Playlists", 10),
                                Triple("SEDANG NAIK", "Trending Songs", 12),
                                Triple("TANGGA LAGU HARIAN", "Daily Top 100", 14),
                                Triple("TANGGA LAGU KOTA", "City Charts", 16),
                                Triple("EKSKLUSIF", "Only on Apple Music", 18)
                            )
                            appleSections.forEach { (sub, title, off) ->
                                val secItems = sectionFor(title, off)
                                if (title == "Daily Top 100") {
                                    item(key = "am_$title") {
                                        SectionHeaderWithPlayAll(
                                            subtitle = sub,
                                            title = title,
                                            onPlayAll = { playAll(secItems) }
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        val cols = secItems.withIndex().toList().chunked(4)
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            items(cols) { col ->
                                                Column(
                                                    modifier = Modifier.width(305.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    col.forEach { indexed ->
                                                        YtMusicQuickPickRow(
                                                            item = indexed.value,
                                                            rank = indexed.index + 1,
                                                            onClick = { playListItem(indexed.value, secItems) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    item(key = "am_$title") {
                                        SquareCarouselSection(
                                            subtitle = sub,
                                            title = title,
                                            sectionItems = secItems,
                                            onPlayAll = { playAll(secItems) },
                                            onItemClick = { playListItem(it, secItems) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else         if (isYouTubeVideo) {
            // Authentic YouTube Android Category Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(YouTubeVideoChip.entries) { chip ->
                    val selected = state.selectedYouTubeChip == chip
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectYouTubeChip(chip) },
                        label = {
                            Text(
                                text = chip.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TextPrimary,
                            selectedLabelColor = CyberBackground,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            labelColor = TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.White.copy(alpha = 0.14f),
                            selectedBorderColor = TextPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (val ytFeed = state.youtubeVideoFeedState) {
                is Resource.Loading -> CyberLoadingView("Memuat beranda YouTube...")
                is Resource.Empty -> CyberEmptyView(
                    title = "Beranda Kosong",
                    subtitle = "Tidak ada video untuk kategori ini.",
                    actionLabel = "Muat Ulang",
                    onAction = viewModel::refresh
                )
                is Resource.Error -> CyberErrorView(
                    message = ytFeed.message,
                    onRetry = viewModel::refresh
                )
                is Resource.Success -> {
                    val allVideos = ytFeed.data
                    val topVideos = allVideos.take(2)
                    val shortsItems = allVideos.drop(2).take(8).ifEmpty { allVideos }
                    val remainingVideos = allVideos.drop(2)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(topVideos, key = { "yt_top_${it.id}" }) { video ->
                            YouTubeAuthenticVideoCard(
                                item = video,
                                isFavorite = video.id in favoriteIds,
                                onClick = { playListItem(video, allVideos) },
                                onToggleFavorite = { viewModel.toggleFavorite(video) }
                            )
                        }

                        if (shortsItems.isNotEmpty()) {
                            item {
                                YouTubeShortsShelf(
                                    shorts = shortsItems,
                                    onItemClick = { shortItem -> playListItem(shortItem, allVideos) }
                                )
                            }
                        }

                        items(remainingVideos, key = { "yt_rest_${it.id}" }) { video ->
                            YouTubeAuthenticVideoCard(
                                item = video,
                                isFavorite = video.id in favoriteIds,
                                onClick = { playListItem(video, allVideos) },
                                onToggleFavorite = { viewModel.toggleFavorite(video) }
                            )
                        }
                    }
                }
            }
            return@Column
        }

        // YouTube Music Mood Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HomeMoodChip.entries) { chip ->
                val selected = state.selectedChip == chip
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.selectChip(chip) },
                    label = {
                        Text(
                            text = chip.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TextPrimary,
                        selectedLabelColor = CyberBackground,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                        labelColor = TextPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        selectedBorderColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (val feed = state.feedState) {
            is Resource.Loading -> CyberLoadingView("Memuat musik Indonesia...")
            is Resource.Empty -> CyberEmptyView(
                title = "Feed Kosong",
                subtitle = "Tidak ada konten untuk kategori ini.",
                actionLabel = "Muat Ulang",
                onAction = viewModel::refresh
            )
            is Resource.Error -> CyberErrorView(
                message = feed.message,
                onRetry = viewModel::refresh
            )
            is Resource.Success -> {
                val items = feed.data
                // Rotate full queue without truncating items so Play Next never stops early
                fun rotateFullQueue(offset: Int): List<MediaItem> {
                    if (items.isEmpty()) return emptyList()
                    val start = offset % items.size
                    return items.drop(start) + items.take(start)
                }

                val forgottenFavorites = favorites.reversed().ifEmpty { rotateFullQueue(0) }
                val similarTo = rotateFullQueue(2)
                val realPlaylistsAndMixes = items.filter {
                    it.videoId == null ||
                        it.durationText.contains("MIX", ignoreCase = true) ||
                        it.durationText.contains("PLAYLIST", ignoreCase = true) ||
                        it.category?.contains("Mix", ignoreCase = true) == true ||
                        it.category?.contains("Playlist", ignoreCase = true) == true
                }
                val songOnlyItems = items.filter { !it.videoId.isNullOrBlank() }.ifEmpty { items }
                val mixSongs = realPlaylistsAndMixes.ifEmpty { rotateFullQueue(4) }
                val compilations = (realPlaylistsAndMixes.reversed() + songOnlyItems).distinctBy { it.id }
                val popPicks = songOnlyItems
                val videoForYou = rotateFullQueue(3)
                val communityTrending = (realPlaylistsAndMixes + rotateFullQueue(5)).distinctBy { it.id }
                val rockIndo = rotateFullQueue(7)
                val quickPicks = rotateFullQueue(0)
                val albumsForYou = rotateFullQueue(8)
                val coversAndRemixes = rotateFullQueue(9)
                val weatherSongs = rotateFullQueue(10)
                val longDuration = rotateFullQueue(11)
                val newReleases = rotateFullQueue(12)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    if (recentlyPlayed.isNotEmpty()) {
                        item {
                            SquareCarouselSection(
                                subtitle = "RIWAYAT ANDA",
                                title = "Dengarkan lagi",
                                sectionItems = recentlyPlayed,
                                onPlayAll = { playAll(recentlyPlayed) },
                                onItemClick = { playListItem(it, recentlyPlayed) }
                            )
                        }
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "KOLEKSI LAMA ANDA",
                            title = "Favorit yang terlupakan",
                            sectionItems = forgottenFavorites,
                            onPlayAll = { playAll(forgottenFavorites) },
                            onItemClick = { playListItem(it, forgottenFavorites) }
                        )
                    }

                    item {
                        val anchor = recentlyPlayed.firstOrNull()?.artistOrChannel ?: items.firstOrNull()?.artistOrChannel ?: "Artis Favorit"
                        SquareCarouselSection(
                            subtitle = "MIRIP DENGAN",
                            title = anchor,
                            sectionItems = similarTo,
                            onPlayAll = { playAll(similarTo) },
                            onItemClick = { playListItem(it, similarTo) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "DIBUAT UNTUK ANDA",
                            title = "Mix lagu",
                            sectionItems = mixSongs,
                            onPlayAll = { playAll(mixSongs) },
                            onItemClick = { playListItem(it, mixSongs) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "KOLEKSI PILIHAN",
                            title = "Kompilasi untuk anda",
                            sectionItems = compilations,
                            onPlayAll = { playAll(compilations) },
                            onItemClick = { playListItem(it, compilations) }
                        )
                    }

                    item {
                        QuickPickColumnSection(
                            subtitle = "GENRE POPULER",
                            title = "Pop",
                            sectionItems = popPicks,
                            onPlayAll = { playAll(popPicks) },
                            onItemClick = { playListItem(it, popPicks) }
                        )
                    }

                    item {
                        WideVideoCarouselSection(
                            subtitle = "TONTON SEKARANG",
                            title = "Video musik untuk anda",
                            sectionItems = videoForYou,
                            onPlayAll = { playAll(videoForYou) },
                            onItemClick = { playListItem(it, videoForYou) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "KOMUNITAS INDONESIA",
                            title = "Playlist trending komunitas",
                            sectionItems = communityTrending,
                            onPlayAll = { playAll(communityTrending) },
                            onItemClick = { playListItem(it, communityTrending) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "ENERGI & GITAR",
                            title = "Musik rock indonesia",
                            sectionItems = rockIndo,
                            onPlayAll = { playAll(rockIndo) },
                            onItemClick = { playListItem(it, rockIndo) }
                        )
                    }

                    item {
                        QuickPickColumnSection(
                            subtitle = "MULAI RADIO DARI LAGU",
                            title = "Pintasan cepat",
                            sectionItems = quickPicks,
                            onPlayAll = { playAll(quickPicks) },
                            onItemClick = { playListItem(it, quickPicks) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "REKOMENDASI ALBUM",
                            title = "Album untuk kamu",
                            sectionItems = albumsForYou,
                            onPlayAll = { playAll(albumsForYou) },
                            onItemClick = { playListItem(it, albumsForYou) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "VERSI UNIK & REMIX",
                            title = "Cover dan remix",
                            sectionItems = coversAndRemixes,
                            onPlayAll = { playAll(coversAndRemixes) },
                            onItemClick = { playListItem(it, coversAndRemixes) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "SUASANA HARI INI",
                            title = "Lagu untuk cuaca hari ini",
                            sectionItems = weatherSongs,
                            onPlayAll = { playAll(weatherSongs) },
                            onItemClick = { playListItem(it, weatherSongs) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "PUTAR TANPA HENTI",
                            title = "Durasi panjang",
                            sectionItems = longDuration,
                            onPlayAll = { playAll(longDuration) },
                            onItemClick = { playListItem(it, longDuration) }
                        )
                    }

                    item {
                        SquareCarouselSection(
                            subtitle = "TERBARU MINGGU INI",
                            title = "Rilis baru",
                            sectionItems = newReleases,
                            onPlayAll = { playAll(newReleases) },
                            onItemClick = { playListItem(it, newReleases) }
                        )
                    }

                    item {
                        SectionHeaderWithPlayAll(
                            subtitle = "JELAJAHI",
                            title = "${state.selectedChip.label} • Indonesia",
                            onPlayAll = { playAll(items) }
                        )
                    }
                    items(items, key = { "all_${it.id}" }) { item ->
                        CyberMediaRow(
                            item = item,
                            isFavorite = item.id in favoriteIds,
                            onClick = { playListItem(item, items) },
                            onToggleFavorite = { viewModel.toggleFavorite(item) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderWithPlayAll(
    subtitle: String,
    title: String,
    onPlayAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
            onClick = onPlayAll,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text("Putar semua", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SquareCarouselSection(
    subtitle: String,
    title: String,
    sectionItems: List<MediaItem>,
    onPlayAll: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    if (sectionItems.isEmpty()) return
    Column {
        SectionHeaderWithPlayAll(subtitle = subtitle, title = title, onPlayAll = onPlayAll)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sectionItems) { item ->
                YtMusicSquareCard(item = item, onClick = { onItemClick(item) })
            }
        }
    }
}

@Composable
private fun QuickPickColumnSection(
    subtitle: String,
    title: String,
    sectionItems: List<MediaItem>,
    onPlayAll: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    if (sectionItems.isEmpty()) return
    val columns = sectionItems.chunked(4)
    Column {
        SectionHeaderWithPlayAll(subtitle = subtitle, title = title, onPlayAll = onPlayAll)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(columns) { columnItems ->
                Column(
                    modifier = Modifier.width(305.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    columnItems.forEach { item ->
                        YtMusicQuickPickRow(
                            item = item,
                            rank = null,
                            onClick = { onItemClick(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WideVideoCarouselSection(
    subtitle: String,
    title: String,
    sectionItems: List<MediaItem>,
    onPlayAll: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    if (sectionItems.isEmpty()) return
    Column {
        SectionHeaderWithPlayAll(subtitle = subtitle, title = title, onPlayAll = onPlayAll)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(sectionItems) { item ->
                YtMusicWideVideoCard(item = item, onClick = { onItemClick(item) })
            }
        }
    }
}

@Composable
private fun YtMusicQuickPickRow(
    item: MediaItem,
    rank: Int?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        if (rank != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = rank.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = if (rank <= 3) NeonCyan else TextSecondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(22.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(item.artistOrChannel, item.viewCountText).joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun YtMusicSquareCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(132.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(CyberBackground.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.artistOrChannel,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun YtMusicWideVideoCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(240.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(135.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CyberBackground.copy(alpha = 0.85f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = item.durationText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(item.artistOrChannel, item.viewCountText).joinToString(" • "),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


@Composable
private fun YouTubeAuthenticVideoCard(
    item: MediaItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isMixOrPlaylist = item.videoId == null ||
        item.durationText.contains("Mix", ignoreCase = true) ||
        item.durationText.contains("PLAYLIST", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        if (isMixOrPlaylist) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(Color.White.copy(alpha = 0.20f))
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(CyberSurface)
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFFFF0033), modifier = Modifier.size(48.dp))
                }
            }
            if (isMixOrPlaylist) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.84f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Radio,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (item.durationText.contains("Mix", ignoreCase = true)) "Mix" else "Playlist",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (item.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.durationText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            val initial = item.artistOrChannel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "Y"
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFFF0033), NeonPurple))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.artistOrChannel}${if (item.durationText.isNotBlank()) " • ${item.durationText}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color(0xFFFF0033) else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun YouTubeShortsShelf(
    shorts: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFF0033)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Shorts",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(shorts, key = { "yt_short_${it.id}" }) { item ->
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .height(242.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberSurface)
                        .clickable { onItemClick(item) }
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                                    startY = 180f
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.artistOrChannel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
