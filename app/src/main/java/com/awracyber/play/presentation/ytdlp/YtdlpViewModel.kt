package com.awracyber.play.presentation.ytdlp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awracyber.play.data.remote.ytdlp.YtdlpDownloadMode
import com.awracyber.play.data.remote.ytdlp.YtdlpManager
import com.awracyber.play.data.remote.ytdlp.YtdlpVideoInfo
import com.awracyber.play.domain.model.MediaItem
import com.awracyber.play.presentation.player.PlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class YtdlpUiState(
    val urlInput: String = "",
    val downloadMode: YtdlpDownloadMode = YtdlpDownloadMode.SINGLE,
    val audioOnly: Boolean = false,
    val selectedMp3Bitrate: Int = 320,
    val selectedVideoQuality: Int = 720,
    val isFetchingInfo: Boolean = false,
    val videoInfo: YtdlpVideoInfo? = null,
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val statusLog: String = "",
    val isUpdatingBinary: Boolean = false,
    val downloads: List<MediaItem> = emptyList()
)

@HiltViewModel
class YtdlpViewModel @Inject constructor(
    private val ytdlpManager: YtdlpManager,
    private val playbackManager: PlaybackManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(YtdlpUiState())
    val uiState: StateFlow<YtdlpUiState> = _uiState.asStateFlow()

    private val activeProcessId = "awra_ytdlp_dl"

    init {
        refreshDownloads()
        viewModelScope.launch {
            ytdlpManager.pendingUrl.collect { url ->
                if (url.isNotBlank()) {
                    _uiState.update { it.copy(urlInput = url) }
                    ytdlpManager.setPendingUrl("")
                }
            }
        }
    }

    fun onUrlChange(url: String) {
        _uiState.update { it.copy(urlInput = url) }
    }

    fun setDownloadMode(mode: YtdlpDownloadMode) {
        _uiState.update { it.copy(downloadMode = mode) }
    }

    fun setAudioOnly(audioOnly: Boolean) {
        _uiState.update { it.copy(audioOnly = audioOnly) }
    }

    fun setMp3Bitrate(bitrate: Int) {
        _uiState.update { it.copy(selectedMp3Bitrate = bitrate) }
    }

    fun setVideoQuality(height: Int) {
        _uiState.update { it.copy(selectedVideoQuality = height) }
    }

    fun refreshDownloads() {
        viewModelScope.launch {
            val files = ytdlpManager.listDownloadedFiles()
            _uiState.update { it.copy(downloads = files) }
        }
    }

    fun updateYtdlp() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingBinary = true, statusLog = "Memperbarui binary yt-dlp...") }
            ytdlpManager.updateBinary()
                .onSuccess { status ->
                    _uiState.update { it.copy(isUpdatingBinary = false, statusLog = "Status yt-dlp: $status") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isUpdatingBinary = false, statusLog = "Gagal update yt-dlp: ${err.localizedMessage}") }
                }
        }
    }

    fun fetchInfo() {
        val url = _uiState.value.urlInput.trim()
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingInfo = true, statusLog = "Mengambil info video...") }
            ytdlpManager.fetchInfo(url)
                .onSuccess { info ->
                    _uiState.update { it.copy(isFetchingInfo = false, videoInfo = info, statusLog = "Info siap: ${info.title}") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isFetchingInfo = false, statusLog = "Gagal mengambil info: ${err.localizedMessage}") }
                }
        }
    }

    fun startDownload() {
        val state = _uiState.value
        val url = state.urlInput.trim()
        if (url.isBlank() || state.isDownloading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    progress = 0f,
                    statusLog = "Memulai unduhan (${state.downloadMode.label})..."
                )
            }
            ytdlpManager.download(
                url = url,
                mode = state.downloadMode,
                audioOnly = state.audioOnly,
                mp3BitrateKbps = state.selectedMp3Bitrate,
                videoMaxHeight = state.selectedVideoQuality,
                processId = activeProcessId,
                onProgress = { pct, line ->
                    _uiState.update { it.copy(progress = pct, statusLog = line) }
                }
            ).onSuccess { outPath ->
                refreshDownloads()
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        progress = 1f,
                        statusLog = "Selesai disimpan di $outPath"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusLog = "Unduhan gagal/dibatalkan: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        ytdlpManager.cancel(activeProcessId)
        _uiState.update { it.copy(isDownloading = false, statusLog = "Unduhan dibatalkan.") }
    }

    fun deleteDownloaded(item: MediaItem) {
        viewModelScope.launch {
            val ok = ytdlpManager.deleteDownloadedFile(item)
            if (ok) {
                refreshDownloads()
                _uiState.update { it.copy(statusLog = "File dihapus: ${item.title}") }
            } else {
                _uiState.update { it.copy(statusLog = "Gagal menghapus file: ${item.title}") }
            }
        }
    }

    fun playDownloaded(item: MediaItem) {
        playbackManager.playMedia(item, _uiState.value.downloads)
    }
}
