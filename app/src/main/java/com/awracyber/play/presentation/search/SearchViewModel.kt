package com.awracyber.play.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awracyber.play.domain.model.MediaItem
import com.awracyber.play.domain.model.Resource
import com.awracyber.play.domain.repository.LocalMediaRepository
import com.awracyber.play.domain.repository.SettingsRepository
import com.awracyber.play.domain.usecase.SearchYouTubeUseCase
import com.awracyber.play.domain.usecase.ToggleFavoriteUseCase
import com.awracyber.play.presentation.player.PlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SearchFilterTab(val label: String, val querySuffix: String) {
    ALL("Semua", ""),
    SONGS("Lagu", "official audio lagu"),
    VIDEOS("Video", "official music video"),
    COMMUNITY_PLAYLIST("Playlist Komunitas", "playlist mix"),
    FEATURED_PLAYLIST("Playlist Unggulan", "top playlist terbaik"),
    ARTIST("Artis", "artist music channel"),
    ALBUM("Album", "full album"),
    PROFILE("Profil", "channel profile"),
    PODCAST("Podcast", "podcast indonesia"),
    EPISODE("Episode", "full episode podcast")
}

data class SearchUiState(
    val query: String = "",
    val selectedTab: SearchFilterTab = SearchFilterTab.ALL,
    val resultsState: Resource<List<MediaItem>> = Resource.Empty,
    val hasSearched: Boolean = false
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchYouTubeUseCase: SearchYouTubeUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val localMediaRepository: LocalMediaRepository,
    private val settingsRepository: SettingsRepository,
    private val playbackManager: PlaybackManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    val favoriteIds: StateFlow<Set<String>> = localMediaRepository.observeFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val recentSearches: StateFlow<List<String>> = settingsRepository.settings
        .map { it.recentSearches }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _uiState.update {
            if (newQuery.isBlank()) it.copy(query = newQuery, hasSearched = false)
            else it.copy(query = newQuery)
        }
    }

    fun selectTab(tab: SearchFilterTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (_uiState.value.query.isNotBlank()) {
            submitSearch()
        }
    }

    fun submitSearch(overrideQuery: String? = null) {
        val raw = (overrideQuery ?: _uiState.value.query).trim()
        if (raw.isEmpty()) return
        val suffix = _uiState.value.selectedTab.querySuffix
        val finalQuery = if (suffix.isNotBlank()) "$raw $suffix" else raw
        _uiState.update { it.copy(query = raw, hasSearched = true, resultsState = Resource.Loading) }

        viewModelScope.launch {
            settingsRepository.addSearchHistory(raw)
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searchYouTubeUseCase(finalQuery).collect { res ->
                _uiState.update { it.copy(resultsState = res) }
            }
        }
    }

    fun removeSearchHistory(query: String) {
        viewModelScope.launch { settingsRepository.removeSearchHistory(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { settingsRepository.clearSearchHistory() }
    }

    fun playItem(item: MediaItem, list: List<MediaItem>) {
        playbackManager.playMedia(item, list)
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch { toggleFavoriteUseCase(item) }
    }
}
