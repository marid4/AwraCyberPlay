package com.awranet.mitv4amanager

import android.content.Context
import android.util.Base64
import io.github.rhythmcache.adb.*
import java.io.File

class AdbManager(context: Context) {
    private val keyProvider = FileKeyProvider(File(context.filesDir, "mitv4a_adbkey"))

    suspend fun pair(host: String, pairingPort: Int, code: String): String {
        require(host.isNotBlank() && pairingPort in 1..65535 && code.length == 6) {
            "Periksa IP, port pairing, dan kode 6 digit."
        }
        val result = AdbClient.pairTls(host.trim(), pairingPort, code, keyProvider)
        return if (result.isSuccess) "Pairing berhasil. Sekarang hubungkan memakai port Wireless debugging." 
        else "Pairing gagal: ${result.exceptionOrNull()?.message ?: "kode/port salah"}"
    }

    suspend fun connect(host: String, port: Int, tls: Boolean = false): String {
        require(host.isNotBlank() && port in 1..65535) { "IP atau port tidak valid." }
        val client = if (tls) AdbClient.connectTls(host.trim(), port, keyProvider)
                     else AdbClient.connectTcp(host.trim(), port, keyProvider)
        return try {
            val model = try { client.shell("getprop ro.product.model").stdoutText.trim() } catch (_: Throwable) { "" }
            val androidVer = try { client.shell("getprop ro.build.version.release").stdoutText.trim() } catch (_: Throwable) { "" }
            val device = try { client.shell("getprop ro.product.device").stdoutText.trim() } catch (_: Throwable) { "" }
            "Terhubung: ${model.ifBlank { "Mi TV 4A" }} • Android ${androidVer.ifBlank { "9" }} • ${device.ifBlank { "AXSO0" }}"
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }

    suspend fun shell(host: String, port: Int, command: String, tls: Boolean = false): String {
        require(host.isNotBlank() && port in 1..65535) { "IP atau port tidak valid." }
        val client = if (tls) AdbClient.connectTls(host.trim(), port, keyProvider)
                     else AdbClient.connectTcp(host.trim(), port, keyProvider)
        return try {
            val result = client.shell(command)
            result.stdoutText.trim()
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }

    suspend fun setDefaultLauncher(host: String, port: Int, component: String, tls: Boolean = false): String {
        require(host.isNotBlank() && port in 1..65535) { "IP atau port tidak valid." }
        require(component.isNotBlank() && component.contains("/")) { "Format komponen harus package/Activity" }
        val client = if (tls) AdbClient.connectTls(host.trim(), port, keyProvider)
                     else AdbClient.connectTcp(host.trim(), port, keyProvider)
        return try {
            client.shell("cmd package set-home-activity --user 0 $component")
            client.shell("input keyevent KEYCODE_HOME")
            "Launcher $component berhasil diaktifkan sebagai default Home!"
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }

    suspend fun resolveHomeActivity(host: String, port: Int, packageName: String, tls: Boolean = false): String {
        if (packageName.isBlank()) return ""
        val client = if (tls) AdbClient.connectTls(host.trim(), port, keyProvider)
                     else AdbClient.connectTcp(host.trim(), port, keyProvider)
        return try {
            val out = client.shell("cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME").stdoutText
            val match = out.lineSequence().map { it.trim() }.firstOrNull { it.contains(packageName) && it.contains("/") }
            if (match != null) {
                val m = Regex("([A-Za-z0-9_.]+/[A-Za-z0-9_.$]+)").find(match)
                m?.value ?: ""
            } else ""
        } catch (_: Throwable) {
            ""
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }

    suspend fun installApk(
        host: String,
        port: Int,
        apkBytes: ByteArray,
        tls: Boolean = false,
        onProgress: (String) -> Unit = {}
    ): String {
        require(host.isNotBlank() && port in 1..65535) { "IP atau port tidak valid." }
        require(apkBytes.isNotEmpty()) { "File APK kosong." }

        val client = if (tls) AdbClient.connectTls(host.trim(), port, keyProvider)
                     else AdbClient.connectTcp(host.trim(), port, keyProvider)
        val remotePath = "/data/local/tmp/launcher_installer.apk"

        return try {
            onProgress("Menyiapkan penyimpanan TV...")
            client.shell("rm -f $remotePath")

            val chunkSize = 48 * 1024
            val total = apkBytes.size
            var sent = 0

            while (sent < total) {
                val end = minOf(sent + chunkSize, total)
                val chunk = apkBytes.copyOfRange(sent, end)
                val b64 = Base64.encodeToString(chunk, Base64.NO_WRAP)
                client.shell("echo -n '$b64' | base64 -d >> $remotePath")
                sent = end
                val percent = (sent.toLong() * 100 / total).toInt()
                onProgress("Mengirim APK ke TV: $percent% (${sent / 1024} KB / ${total / 1024} KB)")
            }

            onProgress("Memasang APK di TV...")
            val installOut = client.shell("pm install -r -d $remotePath").stdoutText.trim()
            client.shell("rm -f $remotePath")

            if (installOut.contains("Success", ignoreCase = true)) {
                "Pemasangan berhasil! APK terpasang."
            } else {
                "Pemasangan selesai dengan respon: $installOut"
            }
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }

    suspend fun setWallpaper(
        host: String,
        port: Int,
        imageBytes: ByteArray,
        tls: Boolean = false,
        onProgress: (String) -> Unit = {}
    ): String {
        require(host.isNotBlank() && port in 1..65535) { "IP atau port tidak valid." }
        require(imageBytes.isNotEmpty()) { "File gambar kosong." }

        val client = if (tls) AdbClient.connectTls(host.trim(), port, keyProvider)
                     else AdbClient.connectTcp(host.trim(), port, keyProvider)
        val remotePath = "/sdcard/wallpaper.jpg"

        return try {
            onProgress("Menyiapkan penyimpanan TV...")
            client.shell("rm -f $remotePath")

            val chunkSize = 48 * 1024
            val total = imageBytes.size
            var sent = 0

            while (sent < total) {
                val end = minOf(sent + chunkSize, total)
                val chunk = imageBytes.copyOfRange(sent, end)
                val b64 = Base64.encodeToString(chunk, Base64.NO_WRAP)
                client.shell("echo -n '$b64' | base64 -d >> $remotePath")
                sent = end
                val percent = (sent.toLong() * 100 / total).toInt()
                onProgress("Mengirim Background ke TV: $percent% (${sent / 1024} KB / ${total / 1024} KB)")
            }

            onProgress("Menerapkan background di TV...")
            // Berikan izin akses storage ke launcher
            client.shell("pm grant com.spocky.projengmenu android.permission.READ_EXTERNAL_STORAGE 2>/dev/null; true")
            client.shell("pm grant com.spocky.projengmenu android.permission.WRITE_EXTERNAL_STORAGE 2>/dev/null; true")
            client.shell("pm grant me.efesser.flauncher android.permission.READ_EXTERNAL_STORAGE 2>/dev/null; true")
            client.shell("pm grant me.efesser.flauncher android.permission.WRITE_EXTERNAL_STORAGE 2>/dev/null; true")

            // Salin file ke semua direktori target umum
            client.shell("mkdir -p /sdcard/Pictures /sdcard/Download /sdcard/Wallpapers /sdcard/Android/data/com.spocky.projengmenu/files/wallpapers /sdcard/Android/media/com.spocky.projengmenu/files/wallpapers /sdcard/Android/data/me.efesser.flauncher/files /sdcard/Android/data/com.gathin.tvhome/files 2>/dev/null; true")
            client.shell("cp $remotePath /sdcard/Pictures/wallpaper.jpg 2>/dev/null; true")
            client.shell("cp $remotePath /sdcard/Download/wallpaper.jpg 2>/dev/null; true")
            client.shell("cp $remotePath /sdcard/Wallpapers/wallpaper.jpg 2>/dev/null; true")
            client.shell("cp $remotePath /sdcard/Android/data/com.spocky.projengmenu/files/wallpapers/wallpaper.jpg 2>/dev/null; true")
            client.shell("cp $remotePath /sdcard/Android/media/com.spocky.projengmenu/files/wallpapers/wallpaper.jpg 2>/dev/null; true")
            client.shell("cp $remotePath /sdcard/Android/data/me.efesser.flauncher/files/wallpaper.jpg 2>/dev/null; true")
            client.shell("cp $remotePath /sdcard/Android/data/com.gathin.tvhome/files/wallpaper.jpg 2>/dev/null; true")

            // Scan media
            client.shell("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://$remotePath 2>/dev/null; true")
            client.shell("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/wallpaper.jpg 2>/dev/null; true")

            // Trigger intent ke Projectivy dan broadcast
            client.shell("am start -a android.intent.action.ATTACH_DATA -d file://$remotePath -t 'image/*' -p com.spocky.projengmenu 2>/dev/null; true")
            client.shell("am broadcast -a android.intent.action.WALLPAPER_CHANGED 2>/dev/null; true")
            client.shell("am broadcast -a zone.vgs.cleantv.RELOAD_CONFIG -p com.gathin.tvhome 2>/dev/null; true")
            client.shell("am broadcast -a com.gathin.tvhome.RELOAD 2>/dev/null; true")
            client.shell("input keyevent KEYCODE_HOME")

            "Background berhasil dikirim ke TV dan izin launcher telah diberikan!"
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }

    suspend fun captureScreen(host: String, port: Int, tls: Boolean = false): ByteArray {
        require(host.isNotBlank() && port in 1..65535) { "IP atau port tidak valid." }
        val client = if (tls) AdbClient.connectTls(host.trim(), port, keyProvider)
                     else AdbClient.connectTcp(host.trim(), port, keyProvider)
        val remotePath = "/data/local/tmp/mitv_screen.png"
        return try {
            val cmd = "screencap -p $remotePath && base64 $remotePath && rm -f $remotePath"
            val result = client.shell(cmd)
            val cleanB64 = result.stdoutText.replace("\r", "").replace("\n", "").trim()
            if (cleanB64.isEmpty()) {
                throw IllegalStateException("Gagal mengambil gambar layar TV: data kosong.")
            }
            Base64.decode(cleanB64, Base64.DEFAULT)
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }
}
