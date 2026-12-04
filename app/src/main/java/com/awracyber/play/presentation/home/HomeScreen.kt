package com.awracyber.play.presentation.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.awracyber.play.presentation.theme.CyberSurfaceBorder
import com.awracyber.play.presentation.theme.CyberSurfaceElevated
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary

@Composable
fun HomeScreen(
    onNavigateToSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()

    val isJoox = state.activePlatform == HomePlatform.JOOX
    val jooxGreen = Color(0xFF00E676)

    fun playListItem(item: MediaItem, queue: List<MediaItem>) {
        viewModel.playItem(item, queue)
        onOpenPlayer()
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
                    colors = if (isJoox) {
                        listOf(Color(0xFF0A241A), CyberBackground, CyberBackground)
                    } else {
                        listOf(Color(0xFF1A102B), CyberBackground, CyberBackground)
                    }
                )
            )
    ) {
        // Top Header (YouTube Music / JOOX Indonesia)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isJoox) Brush.linearGradient(listOf(jooxGreen, NeonCyan))
                            else Brush.linearGradient(listOf(Color(0xFFFF0033), NeonPurple))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isJoox) CyberBackground else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isJoox) "JOOX" else "Music",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CyberSurfaceElevated)
                        .border(1.dp, (if (isJoox) jooxGreen else NeonCyan).copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    val badge = when {
                        isJoox && state.jooxLoggedIn -> "ID VIP"
                        isJoox -> "ID"
                        state.youtubeLoggedIn -> "AKUN GOOGLE"
                        else -> "AKUN TAMU"
                    }
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isJoox) jooxGreen else NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonPurple.copy(alpha = 0.25f))
                        .clickable {
                            val next = if (isJoox) HomePlatform.YOUTUBE else HomePlatform.JOOX
                            viewModel.selectPlatform(next)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isJoox) "Ke YouTube" else "Ke JOOX",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateToSearch) {
                    Icon(Icons.Default.Search, contentDescription = "Cari", tint = TextPrimary)
                }
                IconButton(onClick = viewModel::refresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang", tint = if (isJoox) jooxGreen else NeonCyan)
                }
            }
        }

        if (isJoox) {
            // JOOX Indonesia Tabs (Discover, Top Charts, Radio, Karaoke, Playlist)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(JooxTab.entries) { tab ->
                    val selected = state.selectedJooxTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectJooxTab(tab) },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = jooxGreen,
                            selectedLabelColor = CyberBackground,
                            containerColor = CyberSurfaceElevated.copy(alpha = 0.78f),
                            labelColor = TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CyberSurfaceBorder,
                            selectedBorderColor = jooxGreen
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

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
                    val newReleases = rotateQueue(4)
                    val radioMix = rotateQueue(8)
                    val karaokeHits = rotateQueue(12)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // JOOX Indonesia Hero Banner
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF00C853).copy(alpha = 0.28f), CyberSurfaceElevated)
                                        )
                                    )
                                    .border(1.dp, jooxGreen.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("JOOX INDONESIA", style = MaterialTheme.typography.labelSmall, color = jooxGreen, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Top 100 Lagu Indonesia", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text("Antrean putar penuh tanpa batas • ${items.size} lagu", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = { playAll(items) },
                                        colors = ButtonDefaults.buttonColors(containerColor = jooxGreen)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = CyberBackground)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Putar semua", color = CyberBackground, fontWeight = FontWeight.Bold)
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

                        // JOOX Top Charts Ranked Columns (Unlimited queue)
                        item {
                            SectionHeaderWithPlayAll(
                                subtitle = "TANGGA LAGU INDONESIA",
                                title = "JOOX Top Charts",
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

                        // Rilis Baru Indonesia
                        item {
                            SquareCarouselSection(
                                subtitle = "RILIS BARU",
                                title = "Rilis Baru Indonesia",
                                sectionItems = newReleases,
                                onPlayAll = { playAll(newReleases) },
                                onItemClick = { playListItem(it, newReleases) }
                            )
                        }

                        // JOOX Radio & Mix
                        item {
                            SquareCarouselSection(
                                subtitle = "JOOX RADIO",
                                title = "Mix & Radio Pilihan",
                                sectionItems = radioMix,
                                onPlayAll = { playAll(radioMix) },
                                onItemClick = { playListItem(it, radioMix) }
                            )
                        }

                        // JOOX Karaoke Hits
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
                        containerColor = CyberSurfaceElevated.copy(alpha = 0.78f),
                        labelColor = TextPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = CyberSurfaceBorder,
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
                val mixSongs = rotateFullQueue(4)
                val compilations = rotateFullQueue(6)
                val popPicks = rotateFullQueue(1)
                val videoForYou = rotateFullQueue(3)
                val communityTrending = rotateFullQueue(5)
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
            Text("Putar semua", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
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
                .background(CyberSurface),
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
                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = NeonCyan)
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
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(10.dp)),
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
                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(36.dp))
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
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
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
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp)),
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
                    color = NeonCyan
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
