package com.awranet.mitv4amanager

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class GithubReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val htmlUrl: String
)

object GithubUpdater {
    const val REPO = "Marid4/TvKu"

    fun getCurrentVersionName(context: Context): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: "1.0"
        } catch (_: Throwable) {
            "1.0"
        }
    }

    fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
        val rParts = remoteTag.trim().removePrefix("v").removePrefix("V")
            .split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val lParts = localVersion.trim().removePrefix("v").removePrefix("V")
            .split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }


    fun fetchLatestApkFromRepo(repo: String): GithubReleaseInfo? {
        val url = URL("https://api.github.com/repos/$repo/releases/latest")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "MiTV4AManager")
        val code = conn.responseCode
        if (code != HttpURLConnection.HTTP_OK) {
            conn.disconnect()
            if (code == 404) return null
            throw IOException("GitHub API HTTP $code")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val json = JSONObject(body)
        val tag = json.optString("tag_name", "").trim()
        val assets = json.optJSONArray("assets")
        var releaseApk = ""
        var anyApk = ""
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val item = assets.getJSONObject(i)
                val name = item.optString("name", "")
                val dl = item.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                    if (name.contains("release", ignoreCase = true)) {
                        releaseApk = dl
                        break
                    } else if (anyApk.isBlank()) {
                        anyApk = dl
                    }
                }
            }
        }
        val finalApkUrl = releaseApk.ifBlank { anyApk }
        if (finalApkUrl.isBlank()) return null

        return GithubReleaseInfo(
            tagName = tag.ifBlank { "latest" },
            title = json.optString("name", tag).ifBlank { tag },
            notes = json.optString("body", "").take(400),
            apkUrl = finalApkUrl,
            htmlUrl = json.optString("html_url", "https://github.com/$repo/releases")
        )
    }

    fun checkLatestRelease(currentVersion: String): GithubReleaseInfo? {
        val url = URL("https://api.github.com/repos/$REPO/releases/latest")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "MiTV4AManager/$currentVersion")
        val code = conn.responseCode
        if (code != HttpURLConnection.HTTP_OK) {
            conn.disconnect()
            if (code == 404) return null
            throw IOException("GitHub API HTTP $code")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val json = JSONObject(body)
        val tag = json.optString("tag_name", "").trim()
        if (tag.isBlank() || !isNewerVersion(tag, currentVersion)) {
            return null
        }

        val assets = json.optJSONArray("assets")
        var releaseApk = ""
        var anyApk = ""
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val item = assets.getJSONObject(i)
                val name = item.optString("name", "")
                val dl = item.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                    if (name.contains("release", ignoreCase = true)) {
                        releaseApk = dl
                        break
                    } else if (anyApk.isBlank()) {
                        anyApk = dl
                    }
                }
            }
        }
        val finalApkUrl = releaseApk.ifBlank { anyApk }
        if (finalApkUrl.isBlank()) return null

        return GithubReleaseInfo(
            tagName = tag,
            title = json.optString("name", tag).ifBlank { tag },
            notes = json.optString("body", "").take(600),
            apkUrl = finalApkUrl,
            htmlUrl = json.optString("html_url", "https://github.com/$REPO/releases")
        )
    }

    fun downloadAndInstallUpdate(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit
    ) {
        var currentUrl = apkUrl
        var redirects = 0
        var outFile: File? = null

        while (redirects < 8) {
            val u = URL(currentUrl)
            val conn = u.openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 20000
            conn.readTimeout = 45000
            conn.setRequestProperty("User-Agent", "MiTV4AManager")
            conn.connect()
            val code = conn.responseCode

            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                    ?: throw IOException("HTTP $code tanpa lokasi redirect")
                currentUrl = if (loc.startsWith("http")) loc else URL(u, loc).toString()
                conn.disconnect()
                redirects++
                continue
            }

            if (code != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP $code saat mengunduh update")
            }

            val total = conn.contentLength
            val target = File(context.cacheDir, "tvku_update.apk")
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var read: Int
                    var downloaded = 0
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress((downloaded.toLong() * 100 / total).toInt())
                        }
                    }
                }
            }
            conn.disconnect()
            outFile = target
            break
        }

        val apkFile = outFile ?: throw IOException("Gagal mengunduh file update.")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
