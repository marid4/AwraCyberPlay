package com.awracyber.play.data.remote.ytdlp

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.awracyber.play.domain.model.MediaItem
import com.awracyber.play.util.TimeFormatters
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class YtdlpDownloadMode(val label: String) {
    SINGLE("Single"),
    PLAYLIST("Playlist"),
    MIX("Mix (25)")
}

data class YtdlpVideoInfo(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSec: Long,
    val thumbnailUrl: String?
)

@Singleton
class YtdlpManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    @Volatile
    private var initialized = false

    private val _pendingUrl = MutableStateFlow("")
    val pendingUrl: StateFlow<String> = _pendingUrl.asStateFlow()

    fun setPendingUrl(url: String) {
        _pendingUrl.value = url
    }

    @Synchronized
    fun ensureInit(force: Boolean = false) {
        if (!initialized || force) {
            val appCtx = context.applicationContext
            YoutubeDL.getInstance().init(appCtx)
            runCatching { FFmpeg.getInstance().init(appCtx) }
            initialized = true
        }
    }

    fun getOutputDirectory(): File {
        val publicDir = runCatching {
            val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            File(base, "AwraCyberPlay").apply {
                if (!exists()) mkdirs()
            }
        }.getOrNull()

        if (publicDir != null && publicDir.exists() && publicDir.canWrite()) {
            return publicDir
        }

        val appDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
            "AwraCyberPlay"
        )
        if (!appDir.exists()) appDir.mkdirs()
        return appDir
    }

    suspend fun listDownloadedFiles(): List<MediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = getOutputDirectory()
            val files = dir.listFiles()?.filter {
                it.isFile && it.extension.lowercase() in setOf("mp4", "mkv", "webm", "mp3", "m4a", "aac", "ogg")
            }?.sortedByDescending { it.lastModified() }.orEmpty()

            files.map { file ->
                val isVideo = file.extension.lowercase() in setOf("mp4", "mkv", "webm")
                MediaItem(
                    id = "ytdl_${file.absolutePath.hashCode()}",
                    title = file.nameWithoutExtension,
                    artistOrChannel = "Unduhan YTDLP",
                    durationMs = 0L,
                    durationText = file.extension.uppercase(),
                    thumbnailUrl = null,
                    mediaUri = Uri.fromFile(file).toString(),
                    isVideo = isVideo,
                    isRemote = false,
                    sizeBytes = file.length(),
                    folderName = "AwraCyberPlay",
                    filePath = file.absolutePath
                )
            }
        }.getOrElse { emptyList() }
    }

    suspend fun updateBinary(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInit()
            try {
                val status = YoutubeDL.getInstance().updateYoutubeDL(
                    context.applicationContext,
                    YoutubeDL.UpdateChannel._STABLE
                )
                status?.name ?: "UP_TO_DATE"
            } catch (e: Throwable) {
                if (e.message?.contains("not installed", ignoreCase = true) == true ||
                    e.message?.contains("not initialized", ignoreCase = true) == true
                ) {
                    ensureInit(force = true)
                    val retryStatus = YoutubeDL.getInstance().updateYoutubeDL(
                        context.applicationContext,
                        YoutubeDL.UpdateChannel._STABLE
                    )
                    retryStatus?.name ?: "UP_TO_DATE"
                } else {
                    throw e
                }
            }
        }
    }

    suspend fun fetchInfo(url: String): Result<YtdlpVideoInfo> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInit()
            val info = YoutubeDL.getInstance().getInfo(url.trim())
            YtdlpVideoInfo(
                url = url.trim(),
                title = info.title ?: "Video",
                uploader = info.uploader ?: "Unknown",
                durationSec = info.duration.toLong(),
                thumbnailUrl = info.thumbnail
            )
        }
    }

    suspend fun download(
        url: String,
        mode: YtdlpDownloadMode,
        audioOnly: Boolean,
        mp3BitrateKbps: Int,
        videoMaxHeight: Int,
        processId: String,
        onProgress: (Float, String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInit()
            val outDir = getOutputDirectory()
            val request = YoutubeDLRequest(url.trim())
            request.addOption("--no-mtime")
            request.addOption("-o", "${outDir.absolutePath}/%(title).80s.%(ext)s")

            when (mode) {
                YtdlpDownloadMode.SINGLE -> request.addOption("--no-playlist")
                YtdlpDownloadMode.PLAYLIST -> request.addOption("--yes-playlist")
                YtdlpDownloadMode.MIX -> {
                    request.addOption("--yes-playlist")
                    request.addOption("--playlist-end", "25")
                }
            }

            if (audioOnly) {
                request.addOption("-x")
                request.addOption("--audio-format", "mp3")
                val ytQuality = when (mp3BitrateKbps) {
                    320 -> "0"
                    192 -> "5"
                    else -> "7"
                }
                request.addOption("--audio-quality", ytQuality)
            } else {
                request.addOption(
                    "-f",
                    "bestvideo[height<=$videoMaxHeight]+bestaudio/best[height<=$videoMaxHeight]/best"
                )
                request.addOption("--merge-output-format", "mp4")
            }

            YoutubeDL.getInstance().execute(request, processId) { progress, etaInSeconds, line ->
                val pct = (progress / 100f).coerceIn(0f, 1f)
                val statusText = line.ifBlank {
                    "Progress: ${progress.toInt()}% (ETA ${TimeFormatters.formatDuration(etaInSeconds * 1000L)})"
                }
                onProgress(pct, statusText)
            }
            outDir.absolutePath
        }
    }

    suspend fun deleteDownloadedFile(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val path = item.filePath ?: return@runCatching false
            val file = File(path)
            if (file.exists()) file.delete() else false
        }.getOrElse { false }
    }

    fun cancel(processId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
    }
}
