package com.awracyber.play.data.remote.apple

import com.awracyber.play.data.local.datastore.UserPreferencesDataStore
import com.awracyber.play.domain.model.MediaItem
import com.awracyber.play.util.TimeFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppleMusicDataSource @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val prefs: UserPreferencesDataStore
) {
    suspend fun getTopCharts(isVideo: Boolean = false): List<MediaItem> = withContext(Dispatchers.IO) {
        val rssUrl = if (isVideo) {
            "https://rss.applemarketingtools.com/api/v2/id/music/most-played/40/music-videos.json"
        } else {
            "https://rss.applemarketingtools.com/api/v2/id/music/most-played/50/songs.json"
        }
        val rssItems = fetchAppleRss(rssUrl, isVideo)
        if (rssItems.isNotEmpty()) return@withContext rssItems

        val fallbackQuery = if (isVideo) "official music video indonesia" else "hits indonesia populer"
        search(fallbackQuery, isVideo)
    }

    suspend fun search(query: String, isVideo: Boolean = false): List<MediaItem> = withContext(Dispatchers.IO) {
        val settings = prefs.settingsFlow.first()
        val cookie = if (settings.appleMusicLoggedIn) settings.appleMusicCookie else ""
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val mediaType = if (isVideo) "musicVideo" else "music"
        val url = "https://itunes.apple.com/search?term=$encoded&media=$mediaType&country=ID&limit=60"

        val results = runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", "NexSpin/1.0")
            if (cookie.isNotBlank()) builder.header("Cookie", cookie)

            okHttpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val arr = root["results"]?.jsonArray ?: return@use emptyList()
                arr.mapNotNull { el ->
                    val obj = el.jsonObject
                    val trackId = obj["trackId"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val title = obj["trackName"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val artist = obj["artistName"]?.jsonPrimitive?.content ?: "Apple Music"
                    val durationMs = obj["trackTimeMillis"]?.jsonPrimitive?.longOrNull ?: 0L
                    val thumb = obj["artworkUrl100"]?.jsonPrimitive?.content?.replace("100x100", "600x600")
                    val suffix = if (isVideo) "official music video" else "official audio"
                    MediaItem(
                        id = "am_${if (isVideo) "vid" else "tr"}_$trackId",
                        title = title,
                        artistOrChannel = artist,
                        durationMs = durationMs,
                        durationText = TimeFormatters.formatDuration(durationMs),
                        thumbnailUrl = thumb,
                        mediaUri = "apple_query://$artist $title $suffix",
                        isVideo = isVideo,
                        isRemote = true,
                        category = if (isVideo) "Apple Music Video" else "Apple Music Indonesia"
                    )
                }
            }
        }.getOrElse { emptyList() }

        results.ifEmpty { defaultAppleMusicItems(isVideo) }
    }

    private fun fetchAppleRss(url: String, isVideo: Boolean): List<MediaItem> {
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "NexSpin/1.0").build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val results = root["feed"]?.jsonObject?.get("results")?.jsonArray ?: return emptyList()
                results.mapNotNull { el ->
                    val obj = el.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val title = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val artist = obj["artistName"]?.jsonPrimitive?.content ?: "Apple Music"
                    val thumb = obj["artworkUrl100"]?.jsonPrimitive?.content?.replace("100x100", "600x600")
                    val suffix = if (isVideo) "official music video" else "official audio"
                    MediaItem(
                        id = "am_rss_$id",
                        title = title,
                        artistOrChannel = artist,
                        durationMs = 0L,
                        durationText = if (isVideo) "MV" else "AUDIO",
                        thumbnailUrl = thumb,
                        mediaUri = "apple_query://$artist $title $suffix",
                        isVideo = isVideo,
                        isRemote = true,
                        category = if (isVideo) "Apple Music Video" else "Apple Music Top 50 ID"
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun defaultAppleMusicItems(isVideo: Boolean): List<MediaItem> = listOf(
        MediaItem("am_def_1", "Bertaut", "Nadin Amizah", 315000L, "5:15", null, "apple_query://Nadin Amizah Bertaut ${if (isVideo) "official music video" else "official audio"}", isVideo, true, category = "Apple Music"),
        MediaItem("am_def_2", "Hati-Hati di Jalan", "Tulus", 242000L, "4:02", null, "apple_query://Tulus Hati Hati di Jalan ${if (isVideo) "official music video" else "official audio"}", isVideo, true, category = "Apple Music")
    )
}
