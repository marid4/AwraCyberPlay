package com.awracyber.play.presentation.search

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awracyber.play.domain.model.Resource
import com.awracyber.play.presentation.components.CyberEmptyView
import com.awracyber.play.presentation.components.CyberErrorView
import com.awracyber.play.presentation.components.CyberLoadingView
import com.awracyber.play.presentation.components.CyberMediaRow
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberPink
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary

@Composable
fun SearchScreen(
    onOpenPlayer: () -> Unit,
    onOpenPlaylist: () -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val jooxGreen = Color(0xFF00E676)
    val ytRed = Color(0xFFFF0033)
    val spotifyGreen = Color(0xFF1DB954)
    val appleRed = Color(0xFFFA243C)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 16.dp)
    ) {
        Text(
            text = "Cari Konten",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Separate Platform Toggle: YouTube Music vs JOOX
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SearchPlatform.entries.forEach { platform ->
                val selected = state.selectedPlatform == platform
                val activeColor = when (platform) {
                    SearchPlatform.JOOX -> jooxGreen
                    SearchPlatform.YOUTUBE -> ytRed
                    SearchPlatform.SPOTIFY -> spotifyGreen
                    SearchPlatform.APPLE_MUSIC -> appleRed
                    SearchPlatform.YOUTUBE_MUSIC -> NeonCyan
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) activeColor else Color.Transparent)
                        .clickable { viewModel.selectPlatform(platform) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = platform.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected && platform != SearchPlatform.YOUTUBE && platform != SearchPlatform.APPLE_MUSIC) CyberBackground else if (selected) Color.White else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = {
                Text(
                    text = when (state.selectedPlatform) {
                        SearchPlatform.JOOX -> "Cari lagu, video, atau artis di JOOX..."
                        SearchPlatform.SPOTIFY -> "Cari lagu, mix, atau podcast di Spotify..."
                        SearchPlatform.APPLE_MUSIC -> "Cari lagu atau MV di Apple Music..."
                        SearchPlatform.YOUTUBE -> "Cari video, Shorts, atau channel di YouTube..."
                        SearchPlatform.YOUTUBE_MUSIC -> "Cari lagu, album, atau playlist di YT Music..."
                    },
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = when (state.selectedPlatform) {
                    SearchPlatform.JOOX -> jooxGreen
                    SearchPlatform.SPOTIFY -> spotifyGreen
                    SearchPlatform.APPLE_MUSIC -> appleRed
                    SearchPlatform.YOUTUBE -> ytRed
                    SearchPlatform.YOUTUBE_MUSIC -> NeonCyan
                },
                unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                focusedContainerColor = CyberSurface,
                unfocusedContainerColor = CyberSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (!state.hasSearched) {
            if (recentSearches.isEmpty()) {
                CyberEmptyView(
                    title = "Belum Ada Histori Pencarian",
                    subtitle = "Pilih YT Music, YouTube, atau JOOX, lalu ketik kata kunci."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Histori Pencarian Terbaru", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            TextButton(onClick = viewModel::clearSearchHistory) {
                                Text("Hapus Semua", color = CyberPink, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    items(recentSearches, key = { "hist_$it" }) { historyQuery ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable { viewModel.submitSearch(historyQuery) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = historyQuery,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.onQueryChange(historyQuery) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.NorthWest, contentDescription = "Isi Pencarian", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { viewModel.removeSearchHistory(historyQuery) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        } else {
            when (val res = state.resultsState) {
                is Resource.Loading -> CyberLoadingView("Mencari '${state.query}' di ${state.selectedPlatform.label}...")
                is Resource.Empty -> CyberEmptyView(
                    title = "Tidak Ditemukan",
                    subtitle = "Coba kata kunci lain.",
                    actionLabel = "Cari Ulang",
                    onAction = { viewModel.submitSearch() }
                )
                is Resource.Error -> CyberErrorView(
                    message = res.message,
                    onRetry = { viewModel.submitSearch() }
                )
                is Resource.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(res.data, key = { it.id }) { item ->
                            CyberMediaRow(
                                item = item,
                                isFavorite = item.id in favoriteIds,
                                onClick = {
                                    if (viewModel.isPlaylistOrMix(item)) {
                                        viewModel.openPlaylist(item)
                                        onOpenPlaylist()
                                    } else {
                                        viewModel.playItem(item, res.data)
                                        onOpenPlayer()
                                    }
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}
