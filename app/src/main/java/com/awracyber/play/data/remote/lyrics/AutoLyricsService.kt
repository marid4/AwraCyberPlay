package com.awracyber.play.data.remote.lyrics

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.awracyber.play.domain.model.MediaItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class LyricsResult(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val source: String,
    val rawLrc: String = ""
)

@Serializable
private data class LrcLibResponse(
    val trackName: String? = null,
    val artistName: String? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
)

@Singleton
class AutoLyricsService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")

    suspend fun fetchLyrics(item: MediaItem): LyricsResult? = withContext(Dispatchers.IO) {
        // 1. Auto-scan local storage (.lrc beside file, Downloads/AwraCyberPlay, Music, Music/Lyrics)
        val safeTitle = item.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim()
        val candidateFiles = buildList {
            item.filePath?.let { path ->
                val audioFile = File(path)
                add(File(audioFile.parentFile, "${audioFile.nameWithoutExtension}.lrc"))
            }
            val dlDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AwraCyberPlay")
            add(File(dlDir, "$safeTitle.lrc"))
            add(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "$safeTitle.lrc"))
            add(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Lyrics/$safeTitle.lrc"))
        }

        for (lrcFile in candidateFiles) {
            if (lrcFile.exists() && lrcFile.canRead()) {
                val content = runCatching { lrcFile.readText() }.getOrNull()
                if (!content.isNullOrBlank()) {
                    val parsed = parseLrc(content)
                    if (parsed.isNotEmpty()) {
                        return@withContext LyricsResult(parsed, isSynced = true, source = "Local Storage (.lrc)", rawLrc = content)
                    }
                }
            }
        }

        // 2. Query LRCLIB online API
        val cleanTitle = item.title
            .replace(Regex("""\([^)]*\)|\[[^]]*]"""), "")
            .trim()
        val cleanArtist = item.artistOrChannel
            .replace("Unknown Artist", "")
            .trim()

        val queryUrl = if (cleanArtist.isNotBlank()) {
            "https://lrclib.net/api/get?artist_name=${encode(cleanArtist)}&track_name=${encode(cleanTitle)}"
        } else {
            "https://lrclib.net/api/search?q=${encode(cleanTitle)}"
        }

        val dto = runCatching {
            val req = Request.Builder()
                .url(queryUrl)
                .header("User-Agent", "AwraCyberPlay/1.0.12 (Android)")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                if (body.trimStart().startsWith("[")) {
                    json.decodeFromString<List<LrcLibResponse>>(body).firstOrNull()
                } else {
                    json.decodeFromString<LrcLibResponse>(body)
                }
            }
        }.getOrNull() ?: return@withContext null

        val synced = dto.syncedLyrics
        if (!synced.isNullOrBlank()) {
            val parsed = parseLrc(synced)
            if (parsed.isNotEmpty()) {
                return@withContext LyricsResult(parsed, isSynced = true, source = "LRCLIB Synced", rawLrc = synced)
            }
        }

        val plain = dto.plainLyrics
        if (!plain.isNullOrBlank()) {
            val lines = plain.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapIndexed { idx, line -> LyricLine(idx * 4000L, line) }
            return@withContext LyricsResult(lines, isSynced = false, source = "LRCLIB Plain", rawLrc = plain)
        }

        null
    }

    suspend fun downloadLyricsToStorage(item: MediaItem, lyrics: LyricsResult): String? = withContext(Dispatchers.IO) {
        val safeName = item.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").take(60).ifBlank { "lyrics" }
        val fileName = "$safeName.lrc"
        val content = lyrics.rawLrc.ifBlank {
            lyrics.lines.joinToString("\n") { line ->
                val min = (line.timeMs / 60000L)
                val sec = (line.timeMs % 60000L) / 1000L
                val cs = (line.timeMs % 1000L) / 10L
                String.format(Locale.US, "[%02d:%02d.%02d]%s", min, sec, cs, line.text)
            }
        }

        return@withContext runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/AwraCyberPlay")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                "Downloads/AwraCyberPlay/$fileName"
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "AwraCyberPlay"
                ).apply { mkdirs() }
                val outFile = File(dir, fileName)
                outFile.writeText(content, Charsets.UTF_8)
                outFile.absolutePath
            }
        }.getOrNull()
    }

    private fun parseLrc(lrc: String): List<LyricLine> {
        val list = mutableListOf<LyricLine>()
        for (rawLine in lrc.lines()) {
            val match = lrcRegex.find(rawLine.trim()) ?: continue
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val msPart = match.groupValues[3]
            val ms = when (msPart.length) {
                1 -> (msPart.toLongOrNull() ?: 0L) * 100L
                2 -> (msPart.toLongOrNull() ?: 0L) * 10L
                3 -> msPart.toLongOrNull() ?: 0L
                else -> 0L
            }
            val text = match.groupValues[4].trim()
            if (text.isNotEmpty()) {
                list.add(LyricLine((min * 60L + sec) * 1000L + ms, text))
            }
        }
        return list.sortedBy { it.timeMs }
    }

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8")
}
