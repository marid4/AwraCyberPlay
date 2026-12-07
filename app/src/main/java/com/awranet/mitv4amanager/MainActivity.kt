package com.awranet.mitv4amanager

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Candidate(val pkg: String, val group: String, val note: String, val recommended: Boolean)

private val knownCandidates = listOf(
    Candidate("com.miui.tv.analytics", "Telemetri", "Xiaomi Analytics", true),
    Candidate("com.xiaomi.statistic", "Telemetri", "Pelaporan Statistik", true),
    Candidate("com.mitv.tvhome.atv", "PatchWall", "Baris Rekomendasi PatchWall", true),
    Candidate("com.mitv.tvhome.michannel", "PatchWall", "Saluran Siaran Mi TV", true),
    Candidate("com.mitv.tvhome.mitvplus", "PatchWall", "Iklan & Promo Mi TV+", true),
    Candidate("com.xm.webcontent", "PatchWall", "Konten Web Promo Banner", true),
    Candidate("com.xiaomi.floatingframe", "PatchWall", "Overlay Promosi Mengambang", true),
    Candidate("com.xiaomi.mitv.tvmanager", "Layanan Xiaomi", "TV Manager Cleaner", true),
    Candidate("com.xiaomi.mitv.smartshare", "Layanan Xiaomi", "Smart Share", true),
    Candidate("com.mitv.milinkservice", "Layanan Xiaomi", "Mi Cast (Chromecast tetap aktif)", false),
    Candidate("com.xiaomi.mitv.updateservice", "Layanan Xiaomi", "Pembaruan Firmware OTA", false),
    Candidate("com.xiaomi.amazon.alexa", "Layanan Xiaomi", "Integrasi Alexa Voice", true),
    Candidate("com.xiaomi.mimusic2", "Bawaan", "Aplikasi Mi Music", true),
    Candidate("com.google.android.play.games", "Bawaan", "Google Play Games", true),
    Candidate("com.google.android.feedback", "Bawaan", "Pelaporan Feedback", true),
    Candidate("com.google.android.apps.tachyon", "Bawaan", "Google Duo / Meet", true),
    Candidate("fusion.android.tv.demo", "Bawaan", "Demo Toko / Retail", true),
    Candidate("com.google.android.tvrecommendations", "Launcher", "Baris Rekomendasi Google TV", true),
    Candidate("com.google.android.leanbacklauncher.recommendations", "Launcher", "Rekomendasi Leanback", true),
    Candidate("com.xiaomi.tvqs.overseas", "Telemetri", "Quality Service Luar Negeri", true),
    Candidate("com.netflix.ninja", "Streaming", "Netflix TV (jangan hapus jika dipakai)", false),
    Candidate("com.amazon.amazonvideo.livingroom", "Streaming", "Prime Video (opsional)", false),
    Candidate("com.google.android.youtube.tvmusic", "Streaming", "YouTube Music TV", false),
    Candidate("com.google.android.videos", "Streaming", "Google Play Film", false)
)

private val protectedExact = setOf(
    "android", "com.android.systemui", "com.android.vending", "com.google.android.gms",
    "com.google.android.gsf", "com.android.bluetooth", "com.android.tv.settings", "com.android.settings",
    "com.android.shell", "com.android.phone", "com.android.packageinstaller",
    "com.google.android.packageinstaller", "com.android.permissioncontroller",
    "com.google.android.permissioncontroller", "com.android.inputdevices",
    "com.google.android.webview", "com.android.webview", "com.android.externalstorage",
    "com.android.keychain", "com.android.location.fused", "com.google.android.tv.remote.service",
    "com.google.android.tvlauncher", "com.google.android.apps.tv.launcherx",
    "com.google.android.leanbacklauncher", "com.mitv.tvhome", "com.gathin.tvhome", "com.ts.launcher"
)

private val protectedPrefixes = listOf(
    "com.android.providers.", "com.android.networkstack", "com.google.android.networkstack"
)

private val riskyKeywords = listOf(
    "tvinput", "tvservice", "tv.service", "inputmethod", "bluetooth", "rcu", "remote",
    "autopair", "keyboard", "ime", "livetv", "tvcenter", "hdmi", "cec", "setupwizard"
)

enum class PkgCategory(val label: String, val badge: String, val color: Color) {
    SAFE("Aman Dinonaktifkan", "AMAN", Color(0xFF65D6B0)),
    OPTIONAL("Opsional / Hati-hati", "OPSIONAL", Color(0xFFFFD180)),
    PROTECTED("Sistem Inti (Dilarang)", "INTI", Color(0xFFFF8A80))
}

data class TvPackageItem(
    val pkg: String,
    val category: PkgCategory,
    val group: String,
    val note: String,
    val isThirdParty: Boolean
)

fun classifyPackage(pkg: String, isThirdParty: Boolean): TvPackageItem {
    val preset = knownCandidates.firstOrNull { it.pkg.equals(pkg, ignoreCase = true) }
    if (preset != null) {
        val cat = if (preset.recommended) PkgCategory.SAFE else PkgCategory.OPTIONAL
        return TvPackageItem(pkg, cat, preset.group, preset.note, isThirdParty)
    }

    val isProtected = pkg in protectedExact || protectedPrefixes.any { pkg.startsWith(it) }
    val isRisky = riskyKeywords.any { pkg.contains(it, ignoreCase = true) }

    if (isProtected || isRisky) {
        val reason = when {
            pkg in protectedExact -> "Inti Sistem Android / TV"
            protectedPrefixes.any { pkg.startsWith(it) } -> "Network / Provider Stack"
            else -> "Input / Remote / Hardware Service"
        }
        return TvPackageItem(pkg, PkgCategory.PROTECTED, "Sistem Inti", reason, isThirdParty)
    }

    val lower = pkg.lowercase(Locale.ROOT)
    val isBloat = listOf(
        "analytics", "statistic", "feedback", "patchwall", "tvhome.atv",
        "michannel", "floatingframe", "webcontent", "demo", "retail",
        "adservice", "tracking", "log", "bugreport"
    ).any { lower.contains(it) }

    if (isBloat) {
        return TvPackageItem(pkg, PkgCategory.SAFE, "Iklan / Telemetri", "Bloatware bawaan Xiaomi", isThirdParty)
    }

    if (lower.contains("xiaomi") || lower.contains("miui") || lower.contains("mitv")) {
        return TvPackageItem(pkg, PkgCategory.SAFE, "Layanan Xiaomi", "Layanan pendukung Xiaomi", isThirdParty)
    }

    if (isThirdParty) {
        return TvPackageItem(pkg, PkgCategory.OPTIONAL, "Aplikasi Pengguna", "Aplikasi tambahan terpasang", true)
    }

    val isAndroidPrefix = pkg.startsWith("android") || pkg.startsWith("com.android.") || pkg.startsWith("com.google.android.")
    return if (isAndroidPrefix) {
        TvPackageItem(pkg, PkgCategory.PROTECTED, "Komponen OS", "Komponen bawaan OS Android", false)
    } else {
        TvPackageItem(pkg, PkgCategory.OPTIONAL, "Layanan Lainnya", "Periksa sebelum menonaktifkan", false)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val crashFile = File(filesDir, "last_crash.txt")
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                crashFile.writeText("Thread: ${thread.name}\n${throwable.javaClass.name}: ${throwable.message}\n${throwable.stackTraceToString()}")
            } catch (_: Exception) {}
            defaultHandler?.uncaughtException(thread, throwable)
        }

        val adb = AdbManager(this)
        val prefs = getSharedPreferences("mitv4a", MODE_PRIVATE)
        val initialCrash = if (crashFile.exists()) crashFile.readText() else ""

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF65D6B0), secondary = Color(0xFF80CBC4),
                background = Color(0xFF101719), surface = Color(0xFF1A2427)
            )) {
                ManagerScreen(adb, prefs, initialCrash) {
                    crashFile.delete()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManagerScreen(
    adb: AdbManager,
    prefs: android.content.SharedPreferences,
    initialCrash: String,
    onClearCrash: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    val tabTitles = listOf("Konek TV", "Ubah Launcher", "Ubah Background", "Debloat", "Remote TV")

    var host by remember { mutableStateOf(prefs.getString("host", "") ?: "") }
    var port by remember { mutableStateOf(prefs.getString("port", "5555") ?: "5555") }
    var pairingPort by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var tls by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    var tvDetails by remember { mutableStateOf("Belum terhubung ke TV.") }

    var busy by remember { mutableStateOf(false) }
    var crashInfo by remember { mutableStateOf(initialCrash) }

    var tvScreenBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedBgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var activeLauncher by remember { mutableStateOf("") }

    var allPackages by remember { mutableStateOf<List<TvPackageItem>>(emptyList()) }
    var installedPkgs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var disabledPkgs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedToDisable by remember { mutableStateOf(setOf<String>()) }
    var debloatFilterCategory by remember { mutableStateOf<PkgCategory?>(null) }
    var debloatSearchQuery by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(prefs.getStringSet("disabled", emptySet())?.toSet() ?: emptySet()) }
    var showApplyConfirm by remember { mutableStateOf(false) }

    var launcherUrl by remember { mutableStateOf("https://github.com/marid4/MiTV4a-Launcher/releases/download/v3.6-latest/CrbLauncher-com.crb.tv-debug.apk") }
    var component by remember { mutableStateOf("me.efesser.flauncher/.MainActivity") }

    val irHelper = remember { IrRemoteHelper(context) }
    val hasIr = remember { irHelper.hasIrEmitter() }
    var remoteUseIr by remember { mutableStateOf(false) }
    var remoteText by remember { mutableStateOf("") }
    val currentAppVersion = remember { GithubUpdater.getCurrentVersionName(context) }
    var availableUpdate by remember { mutableStateOf<GithubReleaseInfo?>(null) }
    var updateProgress by remember { mutableStateOf<Int?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }

    var logs by remember { mutableStateOf(listOf("Aplikasi Mi TV 4A Manager siap. Masukkan IP lalu tekan Hubungkan.")) }
    val scope = rememberCoroutineScope()

    fun log(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        logs = (logs + "[$time] $msg").takeLast(200)
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            try {
                if (manual) log("Memeriksa update dari GitHub (${GithubUpdater.REPO})...")
                val rel = withContext(Dispatchers.IO) {
                    GithubUpdater.checkLatestRelease(currentAppVersion)
                }
                if (rel != null) {
                    availableUpdate = rel
                    log("Update baru tersedia: ${rel.tagName}")
                } else if (manual) {
                    log("Aplikasi sudah versi terbaru (v$currentAppVersion).")
                }
            } catch (t: Throwable) {
                if (manual) log("Gagal cek update: ${t.message}")
            } finally {
                checkingUpdate = false
            }
        }
    }

    LaunchedEffect(Unit) {
        checkForUpdates(manual = false)
    }

    fun runTask(block: suspend () -> String, onDone: (String) -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val res = withContext(Dispatchers.IO) { block() }
                withContext(Dispatchers.Main) {
                    log(res)
                    onDone(res)
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    val err = "Gagal: ${t.javaClass.simpleName} - ${t.message ?: "Periksa koneksi/IP"}"
                    log(err)
                    android.util.Log.e("MiTV4AManager", "Task error", t)
                }
            } finally {
                busy = false
            }
        }
    }

    fun captureTvScreen() {
        if (host.isBlank()) {
            log("Masukkan IP TV terlebih dahulu.")
            return
        }
        val p = port.toIntOrNull() ?: 5555
        runTask({
            log("Mengambil tangkapan layar TV via ADB...")
            val bytes = adb.captureScreen(host, p, tls)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Gagal mendekode gambar layar TV.")
            withContext(Dispatchers.Main) {
                tvScreenBitmap = bmp
            }
            "Layar TV berhasil dimuat (${bmp.width}x${bmp.height})."
        })
    }

    fun sendTvKey(cmd: String) {
        if (host.isBlank()) return
        val p = port.toIntOrNull() ?: 5555
        runTask({
            adb.shell(host, p, cmd, tls)
            delay(350)
            try {
                val bytes = adb.captureScreen(host, p, tls)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    withContext(Dispatchers.Main) { tvScreenBitmap = bmp }
                }
            } catch (_: Throwable) {}
            "Perintah tombol terkirim."
        })
    }

    fun saveTvScreenJpg(bitmap: Bitmap) {
        runTask({
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "MiTV4A_$ts.jpg"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MiTV4AManager")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Gagal membuat file di Galeri.")
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                        throw IOException("Gagal mengompres gambar JPG.")
                    }
                } ?: throw IOException("Gagal membuka stream Galeri.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Screenshot TV disimpan ke Galeri: Pictures/MiTV4AManager/$fileName"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "MiTV4AManager")
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                outFile.outputStream().use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                        throw IOException("Gagal mengompres gambar JPG.")
                    }
                }
                MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/jpeg"), null)
                "Screenshot TV disimpan: ${outFile.absolutePath}"
            }
        })
    }

    fun shareTvScreen(bitmap: Bitmap) {
        try {
            val shareFile = File(context.cacheDir, "share_tv_screen.jpg")
            shareFile.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan Layar TV"))
            log("Membuka menu bagikan layar TV...")
        } catch (t: Throwable) {
            log("Gagal membagikan layar TV: ${t.message}")
        }
    }

    fun queryActiveLauncher() {
        if (host.isBlank()) return
        val p = port.toIntOrNull() ?: 5555
        runTask({
            val out = adb.shell(host, p, "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME", tls)
            val comp = out.lineSequence().map { it.trim() }.firstOrNull { it.contains("/") } ?: out.trim()
            withContext(Dispatchers.Main) {
                activeLauncher = comp
            }
            "Launcher aktif: $comp"
        })
    }

    fun scanPackages() {
        if (host.isBlank()) {
            log("Masukkan IP TV terlebih dahulu.")
            return
        }
        val p = port.toIntOrNull() ?: 5555
        runTask({
            log("Memindai seluruh paket dari TV...")
            val rawPkgs = adb.shell(host, p, "pm list packages", tls)
                .lineSequence().map { it.removePrefix("package:").trim() }.filter { it.isNotBlank() }.toSet()
            val rawDisabled = adb.shell(host, p, "pm list packages -d", tls)
                .lineSequence().map { it.removePrefix("package:").trim() }.filter { it.isNotBlank() }.toSet()
            val rawThird = adb.shell(host, p, "pm list packages -3", tls)
                .lineSequence().map { it.removePrefix("package:").trim() }.filter { it.isNotBlank() }.toSet()

            val classified = rawPkgs.map { pkg ->
                classifyPackage(pkg, pkg in rawThird)
            }.sortedWith(compareBy({ it.category.ordinal }, { it.pkg }))

            withContext(Dispatchers.Main) {
                installedPkgs = rawPkgs
                disabledPkgs = rawDisabled
                allPackages = classified
            }

            val safeCount = classified.count { it.category == PkgCategory.SAFE }
            val optCount = classified.count { it.category == PkgCategory.OPTIONAL }
            val coreCount = classified.count { it.category == PkgCategory.PROTECTED }

            "Scan selesai: ${classified.size} paket ditemukan ($safeCount Aman, $optCount Opsional, $coreCount Inti)."
        })
    }

    val launcherPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val p = port.toIntOrNull() ?: 5555
            runTask({
                log("Membaca berkas APK dari HP...")
                val tempFile = File(context.cacheDir, "temp_installer.apk")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { input.copyTo(it) }
                } ?: throw IllegalStateException("Gagal membaca berkas APK yang dipilih.")
                
                val pkgInfo = context.packageManager.getPackageArchiveInfo(tempFile.absolutePath, 0)
                val extractedPkg = pkgInfo?.packageName ?: ""
                val bytes = tempFile.readBytes()
                tempFile.delete()

                val installResult = adb.installApk(host, p, bytes, tls) { progress ->
                    log(progress)
                }

                if (installResult.contains("berhasil", ignoreCase = true)) {
                    var targetComp = ""
                    if (extractedPkg.isNotBlank()) {
                        targetComp = adb.resolveHomeActivity(host, p, extractedPkg, tls)
                    }
                    if (targetComp.isBlank() && component.isNotBlank() && (extractedPkg.isBlank() || component.startsWith(extractedPkg))) {
                        targetComp = component
                    }
                    
                    if (targetComp.isNotBlank()) {
                        withContext(Dispatchers.Main) { component = targetComp }
                        adb.setDefaultLauncher(host, p, targetComp, tls)
                        "Pemasangan berhasil! $targetComp otomatis aktif sebagai default Home."
                    } else {
                        "Pemasangan berhasil! APK terpasang di TV."
                    }
                } else {
                    installResult
                }
            })
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val p = port.toIntOrNull() ?: 5555
            runTask({
                log("Membaca file background dari HP...")
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Gagal membaca berkas gambar yang dipilih.")
                
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                withContext(Dispatchers.Main) {
                    selectedBgBitmap = bmp
                }

                val res = adb.setWallpaper(host, p, bytes, tls) { progress ->
                    log(progress)
                }

                // Ambil info launcher aktif dan perbarui layar TV
                delay(400)
                try {
                    val out = adb.shell(host, p, "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME", tls)
                    val comp = out.lineSequence().map { it.trim() }.firstOrNull { it.contains("/") } ?: out.trim()
                    val screenBytes = adb.captureScreen(host, p, tls)
                    val screenBmp = BitmapFactory.decodeByteArray(screenBytes, 0, screenBytes.size)
                    withContext(Dispatchers.Main) {
                        activeLauncher = comp
                        if (screenBmp != null) tvScreenBitmap = screenBmp
                    }
                } catch (_: Throwable) {}

                res
            })
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101719))
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Mi TV 4A Manager", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    text = if (connected) "🟢 Terhubung ke $host:$port" else "⚪ Belum terhubung",
                    fontSize = 12.sp,
                    color = if (connected) Color(0xFF65D6B0) else Color(0xFFFFD180)
                )
            }
            if (connected) {
                OutlinedButton(
                    onClick = { captureTvScreen() },
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("📺 Layar TV", fontSize = 11.sp)
                }
            }
        }

        // 4 Tabs Row
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color(0xFF141D20),
            contentColor = Color(0xFF65D6B0),
            edgePadding = 8.dp
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = {
                        selectedTab = index
                        if (index == 2 && connected) {
                            queryActiveLauncher()
                        }
                    },
                    text = {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == index) Color(0xFF65D6B0) else Color.LightGray
                        )
                    }
                )
            }
        }

        // Active Tab Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> KoneksiTab(
                    host = host,
                    port = port,
                    tls = tls,
                    pairingPort = pairingPort,
                    pairingCode = pairingCode,
                    connected = connected,
                    tvDetails = tvDetails,
                    busy = busy,
                    onHostChange = { host = it; prefs.edit().putString("host", it).apply() },
                    onPortChange = { port = it; prefs.edit().putString("port", it).apply() },
                    onTlsChange = { tls = it },
                    onPairingPortChange = { pairingPort = it },
                    onPairingCodeChange = { pairingCode = it },
                    onConnect = {
                        val p = port.toIntOrNull() ?: 5555
                        runTask({
                            log("Menghubungkan ke $host:$p (TLS=$tls)...")
                            val info = adb.connect(host, p, tls)
                            withContext(Dispatchers.Main) {
                                connected = true
                                tvDetails = info
                            }
                            queryActiveLauncher()
                            info
                        })
                    },
                    onScan = { scanPackages() },
                    onPair = {
                        val pp = pairingPort.toIntOrNull() ?: 0
                        runTask({ adb.pair(host, pp, pairingCode) })
                    },
                    appVersion = currentAppVersion,
                    checkingUpdate = checkingUpdate,
                    onCheckUpdate = { checkForUpdates(manual = true) }
                )
                1 -> LauncherTab(
                    connected = connected,
                    busy = busy,
                    launcherUrl = launcherUrl,
                    tvScreenBitmap = tvScreenBitmap,
                    onLauncherUrlChange = { launcherUrl = it },
                    onPickApk = {
                        launcherPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
                    },
                    onDownloadInstall = {
                        val p = port.toIntOrNull() ?: 5555
                        runTask({
                            log("Mengunduh APK dari: $launcherUrl")
                            var currentUrl = launcherUrl.trim()
                            var redirects = 0
                            var bytes: ByteArray? = null

                            while (redirects < 8) {
                                val u = URL(currentUrl)
                                val conn = u.openConnection() as HttpURLConnection
                                conn.instanceFollowRedirects = true
                                conn.connectTimeout = 25000
                                conn.readTimeout = 45000
                                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                                conn.connect()
                                val code = conn.responseCode

                                if (code in 300..399) {
                                    val loc = conn.getHeaderField("Location")
                                        ?: throw IOException("HTTP $code tanpa lokasi redirect")
                                    currentUrl = if (loc.startsWith("http")) loc else URL(u, loc).toString()
                                    conn.disconnect()
                                    redirects++
                                    log("Mengalihkan unduhan (redirect #$redirects)...")
                                    continue
                                }

                                if (code != HttpURLConnection.HTTP_OK) {
                                    throw IOException("HTTP $code: ${conn.responseMessage}")
                                }

                                val total = conn.contentLength
                                val input = conn.inputStream
                                val output = ByteArrayOutputStream()
                                val buffer = ByteArray(32 * 1024)
                                var read: Int
                                var downloaded = 0

                                while (input.read(buffer).also { read = it } != -1) {
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    if (total > 0 && downloaded % (256 * 1024) < 32 * 1024) {
                                        val pct = (downloaded.toLong() * 100 / total).toInt()
                                        log("Mengunduh APK: $pct% (${downloaded / 1024} KB / ${total / 1024} KB)")
                                    }
                                }
                                input.close()
                                bytes = output.toByteArray()
                                break
                            }

                            val apkData = bytes ?: throw IOException("Gagal mengunduh berkas APK.")
                            val tempApk = File(context.cacheDir, "temp_url_installer.apk")
                            tempApk.writeBytes(apkData)
                            val pkgInfo = context.packageManager.getPackageArchiveInfo(tempApk.absolutePath, 0)
                            val extractedPkg = pkgInfo?.packageName ?: ""
                            tempApk.delete()

                            val installResult = adb.installApk(host, p, apkData, tls) { progress ->
                                log(progress)
                            }

                            if (installResult.contains("berhasil", ignoreCase = true)) {
                                var targetComp = ""
                                if (extractedPkg.isNotBlank()) {
                                    targetComp = adb.resolveHomeActivity(host, p, extractedPkg, tls)
                                }
                                if (targetComp.isNotBlank()) {
                                    withContext(Dispatchers.Main) { component = targetComp }
                                    adb.setDefaultLauncher(host, p, targetComp, tls)
                                    "Pemasangan berhasil! $targetComp otomatis aktif sebagai default Home."
                                } else {
                                    "Pemasangan berhasil! APK terpasang di TV."
                                }
                            } else {
                                installResult
                            }
                        })
                    },
                    onCaptureScreen = { captureTvScreen() },
                    onSendKey = { sendTvKey(it) },
                    onShareScreen = { tvScreenBitmap?.let { shareTvScreen(it) } },
                    onSaveScreenJpg = { tvScreenBitmap?.let { saveTvScreenJpg(it) } }
                )
                2 -> BackgroundTab(
                    connected = connected,
                    busy = busy,
                    selectedBgBitmap = selectedBgBitmap,
                    tvScreenBitmap = tvScreenBitmap,
                    activeLauncher = activeLauncher,
                    onPickWallpaper = {
                        wallpaperPicker.launch(arrayOf("image/*"))
                    },
                    onApplyToProjectivy = {
                        val p = port.toIntOrNull() ?: 5555
                        runTask({
                            log("Menerapkan background ke Projectivy Launcher...")
                            adb.shell(host, p, "am start -a android.intent.action.ATTACH_DATA -d file:///sdcard/wallpaper.jpg -t image/* -p com.spocky.projengmenu", tls)
                            delay(500)
                            captureTvScreen()
                            "Perintah penerapan dikirim ke Projectivy."
                        })
                    },
                    onOpenLauncherSettings = {
                        val p = port.toIntOrNull() ?: 5555
                        runTask({
                            adb.shell(host, p, "am start -n com.spocky.projengmenu/.ui.settings.SettingsActivity 2>/dev/null || am start -a android.settings.SETTINGS", tls)
                            "Membuka menu pengaturan di layar TV."
                        })
                    },
                    onRefreshTvScreen = { captureTvScreen() },
                    onShareScreen = { tvScreenBitmap?.let { shareTvScreen(it) } },
                    onSaveScreenJpg = { tvScreenBitmap?.let { saveTvScreenJpg(it) } },
                    onSendHomeKey = {
                        val p = port.toIntOrNull() ?: 5555
                        runTask({
                            adb.shell(host, p, "input keyevent KEYCODE_HOME", tls)
                            delay(400)
                            captureTvScreen()
                            "Perintah KEYCODE_HOME terkirim ke TV."
                        })
                    }
                )
                3 -> DebloatTab(
                    connected = connected,
                    busy = busy,
                    packages = allPackages,
                    installed = installedPkgs,
                    disabled = disabledPkgs,
                    selected = selectedToDisable,
                    searchQuery = debloatSearchQuery,
                    categoryFilter = debloatFilterCategory,
                    historyCount = history.size,
                    onSearchChange = { debloatSearchQuery = it },
                    onCategoryFilterChange = { debloatFilterCategory = it },
                    onSelectAllSafe = {
                        val safeInstalled = allPackages
                            .filter { it.category == PkgCategory.SAFE && it.pkg in installedPkgs && it.pkg !in disabledPkgs }
                            .map { it.pkg }
                            .toSet()
                        selectedToDisable = safeInstalled
                        log("${safeInstalled.size} paket kategori AMAN dipilih.")
                    },
                    onClearSelection = { selectedToDisable = emptySet() },
                    onToggleSelect = { pkg ->
                        selectedToDisable = if (pkg in selectedToDisable) selectedToDisable - pkg else selectedToDisable + pkg
                    },
                    onApplyDebloat = { showApplyConfirm = true },
                    onRestore = {
                        val p = port.toIntOrNull() ?: 5555
                        runTask({
                            val restored = history.toList()
                            var ok = 0
                            restored.forEach { pkg ->
                                val safe = pkg.replace(Regex("[^A-Za-z0-9_.]"), "")
                                if (safe == pkg) {
                                    adb.shell(host, p, "pm enable $safe", tls)
                                    ok++
                                }
                            }
                            withContext(Dispatchers.Main) {
                                history = emptySet()
                                prefs.edit().remove("disabled").apply()
                            }
                            "Restore selesai: $ok paket dipulihkan."
                        }, onDone = { scanPackages() })
                    },
                    onScanPackages = { scanPackages() }
                )
                4 -> RemoteTab(
                    connected = connected,
                    busy = busy,
                    hasIr = hasIr,
                    useIr = remoteUseIr,
                    remoteText = remoteText,
                    onToggleMode = { remoteUseIr = it },
                    onRemoteTextChange = { remoteText = it },
                    onPressButton = { btn ->
                        if (remoteUseIr) {
                            try {
                                val msg = irHelper.sendButton(btn)
                                log(msg)
                            } catch (t: Throwable) {
                                log("IR Gagal: ${t.message}")
                            }
                        } else {
                            if (!connected || host.isBlank()) {
                                log("Hubungkan ke TV via ADB terlebih dahulu atau pindah ke mode Infrared (IR).")
                            } else {
                                val p = port.toIntOrNull() ?: 5555
                                runTask({
                                    adb.shell(host, p, "input keyevent ${btn.adbKeyCode}", tls)
                                    "Remote ADB '${btn.label}' terkirim."
                                })
                            }
                        }
                    },
                    onOpenSettings = {
                        if (!connected || host.isBlank()) {
                            log("Hubungkan ke TV via ADB terlebih dahulu.")
                        } else {
                            val p = port.toIntOrNull() ?: 5555
                            runTask({
                                adb.shell(host, p, "am start -a android.settings.SETTINGS", tls)
                                "Membuka Pengaturan TV via ADB."
                            })
                        }
                    },
                    onSendText = {
                        if (!connected || host.isBlank()) {
                            log("Hubungkan ke TV via ADB terlebih dahulu.")
                        } else if (remoteText.isNotBlank()) {
                            val p = port.toIntOrNull() ?: 5555
                            val safeText = remoteText.replace("'", "").replace("\"", "").replace(" ", "%s")
                            runTask({
                                adb.shell(host, p, "input text \"$safeText\"", tls)
                                withContext(Dispatchers.Main) { remoteText = "" }
                                "Teks terkirim ke TV."
                            })
                        }
                    }
                )
            }
        }

        // Bottom Scrolling Log Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(135.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1113)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LOG AKTIVITAS ADB", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (crashInfo.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    log("Crash terakhir:\n$crashInfo")
                                    crashInfo = ""
                                    onClearCrash()
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Lihat Crash", fontSize = 11.sp, color = Color(0xFFFF8A80))
                            }
                        }
                        TextButton(
                            onClick = { logs = emptyList() },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Bersihkan", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }

                val logListState = rememberLazyListState()
                LaunchedEffect(logs.size) {
                    if (logs.isNotEmpty()) {
                        logListState.animateScrollToItem(logs.size - 1)
                    }
                }

                LazyColumn(
                    state = logListState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(logs) { line ->
                        Text(
                            text = line,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = when {
                                line.contains("Gagal", ignoreCase = true) || line.contains("Error", ignoreCase = true) -> Color(0xFFFF8A80)
                                line.contains("berhasil", ignoreCase = true) || line.contains("Terhubung", ignoreCase = true) -> Color(0xFF65D6B0)
                                line.contains("Scan selesai", ignoreCase = true) -> Color(0xFF80CBC4)
                                else -> Color(0xFFB0BEC5)
                            }
                        )
                    }
                }
            }
        }
    }

    availableUpdate?.let { rel ->
        AlertDialog(
            onDismissRequest = { if (updateProgress == null) availableUpdate = null },
            title = { Text("Update Tersedia: ${rel.tagName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Versi terpasang: v$currentAppVersion -> Terbaru: ${rel.tagName}", fontSize = 13.sp, color = Color(0xFF65D6B0))
                    if (rel.notes.isNotBlank()) {
                        Text(rel.notes.take(300), fontSize = 11.5.sp, color = Color.LightGray)
                    }
                    updateProgress?.let { pct ->
                        LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth())
                        Text("Mengunduh update: $pct%", fontSize = 11.sp, color = Color(0xFF80CBC4))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = updateProgress == null,
                    onClick = {
                        updateProgress = 0
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    GithubUpdater.downloadAndInstallUpdate(context, rel.apkUrl) { pct ->
                                        scope.launch(Dispatchers.Main) { updateProgress = pct }
                                    }
                                }
                                updateProgress = null
                                availableUpdate = null
                            } catch (t: Throwable) {
                                updateProgress = null
                                log("Gagal unduh update: ${t.message}")
                            }
                        }
                    }
                ) {
                    Text(if (updateProgress == null) "Unduh & Pasang" else "Mengunduh...", color = Color(0xFF65D6B0))
                }
            },
            dismissButton = {
                if (updateProgress == null) {
                    TextButton(onClick = { availableUpdate = null }) { Text("Nanti") }
                }
            }
        )
    }

    if (showApplyConfirm) {
        AlertDialog(
            onDismissRequest = { showApplyConfirm = false },
            title = { Text("Konfirmasi Debloat") },
            text = { Text("Nonaktifkan ${selectedToDisable.size} paket terpilih? Tindakan ini aman dan dapat dibalik melalui tombol Restore.") },
            confirmButton = {
                TextButton(onClick = {
                    showApplyConfirm = false
                    val toApply = selectedToDisable.toList()
                    val p = port.toIntOrNull() ?: 5555
                    runTask({
                        val done = mutableSetOf<String>()
                        toApply.forEach { pkg ->
                            val isBlocked = pkg in protectedExact || protectedPrefixes.any { pkg.startsWith(it) } || riskyKeywords.any { pkg.contains(it, true) }
                            if (!isBlocked && pkg.matches(Regex("[A-Za-z0-9_.]+"))) {
                                adb.shell(host, p, "pm disable-user --user 0 $pkg", tls)
                                done.add(pkg)
                            }
                        }
                        withContext(Dispatchers.Main) {
                            history = history + done
                            prefs.edit().putStringSet("disabled", history).apply()
                            selectedToDisable = selectedToDisable - done
                        }
                        "Debloat selesai: ${done.size} paket dinonaktifkan."
                    }, onDone = { scanPackages() })
                }) { Text("Lanjutkan", color = Color(0xFF65D6B0)) }
            },
            dismissButton = { TextButton(onClick = { showApplyConfirm = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun KoneksiTab(
    host: String,
    port: String,
    tls: Boolean,
    pairingPort: String,
    pairingCode: String,
    connected: Boolean,
    tvDetails: String,
    busy: Boolean,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onTlsChange: (Boolean) -> Unit,
    onPairingPortChange: (String) -> Unit,
    onPairingCodeChange: (String) -> Unit,
    onConnect: () -> Unit,
    onScan: () -> Unit,
    onPair: () -> Unit,
    appVersion: String,
    checkingUpdate: Boolean,
    onCheckUpdate: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("STATUS TV • v$appVersion", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
                        OutlinedButton(
                            onClick = onCheckUpdate,
                            enabled = !checkingUpdate,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(if (checkingUpdate) "Mengecek..." else "🔄 Cek Update", fontSize = 11.sp)
                        }
                    }
                    Text(tvDetails, color = Color.White, fontSize = 13.sp)
                }
            }
        }

        item {
            OutlinedTextField(
                value = host,
                onValueChange = onHostChange,
                label = { Text("IP TV (contoh 192.168.1.170)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = port,
                onValueChange = onPortChange,
                label = { Text("Port koneksi (5555 / Wireless Debugging)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = tls, onCheckedChange = onTlsChange)
                Text("Gunakan Wireless Debugging TLS (Android 11+)", color = Color.White, fontSize = 12.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onConnect,
                    enabled = !busy && host.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Hubungkan")
                }
                OutlinedButton(
                    onClick = onScan,
                    enabled = !busy && connected
                ) {
                    Text("Scan TV")
                }
            }
        }

        if (tls) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E282D)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PAIRING WIRELESS DEBUGGING", fontSize = 12.sp, color = Color(0xFF80CBC4), fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = pairingPort,
                            onValueChange = onPairingPortChange,
                            label = { Text("Pairing Port") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = pairingCode,
                            onValueChange = onPairingCodeChange,
                            label = { Text("Kode Pairing 6 Digit") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(
                            onClick = onPair,
                            enabled = !busy && pairingPort.isNotBlank() && pairingCode.length == 6,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pair Perangkat")
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Petunjuk: Pastikan opsi pengembang (Developer Options) dan USB/Wireless Debugging aktif di TV. Untuk port 5555 standar, pastikan TV dan HP terhubung di Wi-Fi yang sama.",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun LauncherTab(
    connected: Boolean,
    busy: Boolean,
    launcherUrl: String,
    tvScreenBitmap: Bitmap?,
    onLauncherUrlChange: (String) -> Unit,
    onPickApk: () -> Unit,
    onDownloadInstall: () -> Unit,
    onCaptureScreen: () -> Unit,
    onSendKey: (String) -> Unit,
    onShareScreen: () -> Unit,
    onSaveScreenJpg: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tampilan Layar TV Langsung di Aplikasi
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TAMPILAN LAYAR TV", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
                        if (tvScreenBitmap != null) {
                            OutlinedButton(
                                onClick = onCaptureScreen,
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("🔄 Refresh", fontSize = 11.sp)
                            }
                        }
                    }

                    if (tvScreenBitmap != null) {
                        Image(
                            bitmap = tvScreenBitmap.asImageBitmap(),
                            contentDescription = "Tampilan Layar TV",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                        )

                        // Kontrol Remote Navigasi Cepat
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onSendKey("input keyevent KEYCODE_DPAD_LEFT") },
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("◀", fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = { onSendKey("input keyevent KEYCODE_DPAD_UP") },
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("▲", fontSize = 13.sp)
                            }
                            Button(
                                onClick = { onSendKey("input keyevent KEYCODE_DPAD_CENTER") },
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("OK", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onSendKey("input keyevent KEYCODE_DPAD_DOWN") },
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("▼", fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = { onSendKey("input keyevent KEYCODE_DPAD_RIGHT") },
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("▶", fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = { onSendKey("input keyevent KEYCODE_BACK") },
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("↩", fontSize = 13.sp, color = Color(0xFFFFD180))
                            }
                            OutlinedButton(
                                onClick = { onSendKey("input keyevent KEYCODE_HOME") },
                                enabled = !busy && connected,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("🏠", fontSize = 13.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onShareScreen,
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("📤 Share", fontSize = 12.sp)
                            }
                            Button(
                                onClick = onSaveScreenJpg,
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("💾 Save JPG", fontSize = 12.sp)
                            }
                        }
                    } else {
                        Button(
                            onClick = onCaptureScreen,
                            enabled = !busy && connected,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📺 Tampilkan Layar TV di Aplikasi")
                        }
                        Text(
                            "Menampilkan tangkapan layar TV langsung di aplikasi untuk melihat tampilan launcher dan menu TV tanpa harus melihat layar TV.",
                            color = Color.LightGray,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        item {
            Text("PASANG LAUNCHER KE TV", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
            Text(
                "Pasang launcher alternatif dari file HP atau unduh langsung dari link. Launcher akan otomatis dijadikan default Home setelah terpasang.",
                color = Color.LightGray,
                fontSize = 12.sp
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Opsi 1: Dari Berkas HP", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = onPickApk,
                        enabled = !busy && connected,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📂 Pilih APK dari HP & Pasang ke TV (Auto Home)")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Opsi 2: Unduh Langsung dari Link", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = launcherUrl,
                        onValueChange = onLauncherUrlChange,
                        label = { Text("URL Direct APK (bisa diedit)") },
                        placeholder = { Text("https://contoh.com/aplikasi.apk") },
                        trailingIcon = {
                            if (launcherUrl.isNotEmpty()) {
                                TextButton(onClick = { onLauncherUrlChange("") }) {
                                    Text("✕", color = Color.LightGray, fontSize = 13.sp)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = onDownloadInstall,
                        enabled = !busy && connected && launcherUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("⬇️ Unduh & Pasang ke TV (Auto Home)")
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundTab(
    connected: Boolean,
    busy: Boolean,
    selectedBgBitmap: Bitmap?,
    tvScreenBitmap: Bitmap?,
    activeLauncher: String,
    onPickWallpaper: () -> Unit,
    onApplyToProjectivy: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onRefreshTvScreen: () -> Unit,
    onShareScreen: () -> Unit,
    onSaveScreenJpg: () -> Unit,
    onSendHomeKey: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("UBAH BACKGROUND TV", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
            Text(
                "Pilih foto atau gambar dari HP untuk dijadikan background TV Anda.",
                color = Color.LightGray,
                fontSize = 12.sp
            )
        }

        // Preview Background yang Dipilih di HP
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Gambar Background Terpilih", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    
                    if (selectedBgBitmap != null) {
                        Image(
                            bitmap = selectedBgBitmap.asImageBitmap(),
                            contentDescription = "Preview Background HP",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                        )
                        Text(
                            "Resolusi: ${selectedBgBitmap.width} x ${selectedBgBitmap.height} piksel. Berkas tersimpan di TV pada /sdcard/wallpaper.jpg",
                            color = Color(0xFF65D6B0),
                            fontSize = 11.sp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF101719)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Belum ada gambar yang dipilih", color = Color.Gray, fontSize = 12.sp)
                        }
                    }

                    Button(
                        onClick = onPickWallpaper,
                        enabled = !busy && connected,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (selectedBgBitmap == null) "🖼️ Pilih Gambar dari HP & Kirim ke TV" else "🔄 Ganti Gambar Background Lain")
                    }
                }
            }
        }

        // Panduan & Aksi Penerapan Launcher
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("2. Penerapan di Launcher TV", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    
                    if (activeLauncher.isNotBlank()) {
                        Text("Launcher aktif di TV: $activeLauncher", color = Color(0xFFFFD180), fontSize = 11.5.sp)
                    }

                    Text(
                        "• Untuk Projectivy: Tekan tombol 'Terapkan Projectivy' di bawah, atau buka Pengaturan Projectivy -> Appearance -> Wallpaper -> pilih 'User defined folder' (/sdcard/wallpaper.jpg).\n" +
                        "• Untuk FLauncher: Buka Settings (ikon gerigi) -> Wallpaper -> Custom -> pilih berkas wallpaper.jpg.\n" +
                        "• Untuk PatchWall bawaan: PatchWall Xiaomi tidak mendukung foto kustom dari luar. Disarankan menggunakan launcher alternatif (FLauncher / Projectivy).",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onApplyToProjectivy,
                            enabled = !busy && connected,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Terapkan Projectivy", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = onOpenLauncherSettings,
                            enabled = !busy && connected,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Buka Pengaturan", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Pantau Layar TV Hasil Penerapan
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("3. Cek Tampilan TV Saat Ini", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = onRefreshTvScreen,
                            enabled = !busy && connected,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("🔄 Cek Layar TV", fontSize = 11.sp)
                        }
                    }

                    if (tvScreenBitmap != null) {
                        Image(
                            bitmap = tvScreenBitmap.asImageBitmap(),
                            contentDescription = "Tampilan TV Terkini",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onShareScreen,
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("📤 Share", fontSize = 12.sp)
                            }
                            Button(
                                onClick = onSaveScreenJpg,
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("💾 Save JPG", fontSize = 12.sp)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSendHomeKey,
                        enabled = !busy && connected,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🏠 Tampilkan / Refresh Beranda TV")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebloatTab(
    connected: Boolean,
    busy: Boolean,
    packages: List<TvPackageItem>,
    installed: Set<String>,
    disabled: Set<String>,
    selected: Set<String>,
    searchQuery: String,
    categoryFilter: PkgCategory?,
    historyCount: Int,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (PkgCategory?) -> Unit,
    onSelectAllSafe: () -> Unit,
    onClearSelection: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onApplyDebloat: () -> Unit,
    onRestore: () -> Unit,
    onScanPackages: () -> Unit
) {
    val filtered = packages.filter { item ->
        (categoryFilter == null || item.category == categoryFilter) &&
        (searchQuery.isBlank() || item.pkg.contains(searchQuery, true) || item.group.contains(searchQuery, true) || item.note.contains(searchQuery, true))
    }

    val safeTotal = packages.count { it.category == PkgCategory.SAFE }
    val optTotal = packages.count { it.category == PkgCategory.OPTIONAL }
    val protTotal = packages.count { it.category == PkgCategory.PROTECTED }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DEBLOAT & MANAJEMEN PAKET", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
                OutlinedButton(
                    onClick = onScanPackages,
                    enabled = !busy && connected,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Scan TV", fontSize = 11.sp)
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                label = { Text("Cari paket...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { onCategoryFilterChange(null) },
                    label = { Text("Semua (${packages.size})", fontSize = 10.sp) }
                )
                FilterChip(
                    selected = categoryFilter == PkgCategory.SAFE,
                    onClick = { onCategoryFilterChange(PkgCategory.SAFE) },
                    label = { Text("Aman ($safeTotal)", fontSize = 10.sp, color = Color(0xFF65D6B0)) }
                )
                FilterChip(
                    selected = categoryFilter == PkgCategory.OPTIONAL,
                    onClick = { onCategoryFilterChange(PkgCategory.OPTIONAL) },
                    label = { Text("Opsional ($optTotal)", fontSize = 10.sp, color = Color(0xFFFFD180)) }
                )
                FilterChip(
                    selected = categoryFilter == PkgCategory.PROTECTED,
                    onClick = { onCategoryFilterChange(PkgCategory.PROTECTED) },
                    label = { Text("Inti ($protTotal)", fontSize = 10.sp, color = Color(0xFFFF8A80)) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSelectAllSafe,
                    modifier = Modifier.weight(1f),
                    enabled = !busy && packages.isNotEmpty()
                ) {
                    Text("Pilih Rekomendasi Aman", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onClearSelection,
                    enabled = !busy && selected.isNotEmpty()
                ) {
                    Text("Kosongkan", fontSize = 11.sp)
                }
            }
        }

        if (packages.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Belum ada data paket TV.", color = Color.LightGray, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onScanPackages, enabled = !busy && connected) {
                            Text("Mulai Scan Paket TV Sekarang")
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.pkg }) { item ->
                val isProtected = item.category == PkgCategory.PROTECTED
                val isDisabled = item.pkg in disabled
                val isInstalled = item.pkg in installed
                val isChecked = item.pkg in selected

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF182225)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { onToggleSelect(item.pkg) },
                            enabled = !isProtected && isInstalled && !isDisabled
                        )
                        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                            Text(
                                text = item.pkg,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDisabled) Color.Gray else Color.White
                            )
                            Text(
                                text = "${item.group} • ${item.note}",
                                fontSize = 10.5.sp,
                                color = Color.LightGray
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = item.category.badge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = item.category.color
                            )
                            Text(
                                text = when {
                                    isDisabled -> "OFF"
                                    isInstalled -> "ON"
                                    else -> "N/A"
                                },
                                fontSize = 10.sp,
                                color = if (isDisabled) Color(0xFFFF8A80) else Color(0xFF65D6B0)
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onApplyDebloat,
                enabled = !busy && connected && selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Nonaktifkan ${selected.size} Paket Terpilih")
            }
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onRestore,
                enabled = !busy && connected && historyCount > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Restore Semua ($historyCount Paket)")
            }
        }
    }
}


@Composable
private fun RemoteTab(
    connected: Boolean,
    busy: Boolean,
    hasIr: Boolean,
    useIr: Boolean,
    remoteText: String,
    onToggleMode: (Boolean) -> Unit,
    onRemoteTextChange: (String) -> Unit,
    onPressButton: (IrButton) -> Unit,
    onOpenSettings: () -> Unit,
    onSendText: () -> Unit
) {
    var showNumpad by remember { mutableStateOf(false) }
    val canControl = if (useIr) hasIr else (connected && !busy)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode Selector (ADB vs Infrared)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MODE REMOTE TV", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onToggleMode(false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!useIr) Color(0xFF65D6B0) else Color(0xFF263238),
                                contentColor = if (!useIr) Color(0xFF101719) else Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📶 ADB Wi-Fi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onToggleMode(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (useIr) Color(0xFF65D6B0) else Color(0xFF263238),
                                contentColor = if (useIr) Color(0xFF101719) else Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📡 Infrared (IR)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = if (useIr) {
                            if (hasIr) "🟢 IR Blaster terdeteksi (Protokol Xiaomi 36 kHz). Arahkan HP ke TV."
                            else "🔴 HP ini tidak memiliki hardware IR Blaster. Gunakan mode ADB Wi-Fi."
                        } else {
                            if (connected) "🟢 Terhubung via ADB Wi-Fi. Siap mengirim perintah remote."
                            else "🟡 Belum terhubung ke ADB. Hubungkan di tab Konek TV terlebih dahulu."
                        },
                        fontSize = 11.sp,
                        color = Color.LightGray
                    )
                }
            }
        }

        // Top Power / Input / Mute
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onPressButton(IrButton.POWER) },
                            enabled = canControl,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F), contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("⏻ Power", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onPressButton(IrButton.INPUT) },
                            enabled = canControl,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📺 Input", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onPressButton(IrButton.MUTE) },
                            enabled = canControl,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🔇 Mute", fontSize = 12.sp)
                        }
                    }

                    // D-Pad
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { onPressButton(IrButton.UP) },
                            enabled = canControl,
                            modifier = Modifier.width(86.dp).height(46.dp)
                        ) { Text("▲", fontSize = 16.sp) }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { onPressButton(IrButton.LEFT) },
                                enabled = canControl,
                                modifier = Modifier.width(78.dp).height(50.dp)
                            ) { Text("◀", fontSize = 16.sp) }

                            Button(
                                onClick = { onPressButton(IrButton.OK) },
                                enabled = canControl,
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF65D6B0), contentColor = Color(0xFF101719)),
                                modifier = Modifier.size(64.dp)
                            ) { Text("OK", fontSize = 14.sp, fontWeight = FontWeight.Bold) }

                            Button(
                                onClick = { onPressButton(IrButton.RIGHT) },
                                enabled = canControl,
                                modifier = Modifier.width(78.dp).height(50.dp)
                            ) { Text("▶", fontSize = 16.sp) }
                        }

                        Button(
                            onClick = { onPressButton(IrButton.DOWN) },
                            enabled = canControl,
                            modifier = Modifier.width(86.dp).height(46.dp)
                        ) { Text("▼", fontSize = 16.sp) }
                    }

                    // Nav: Back, Home, Menu
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onPressButton(IrButton.BACK) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("↩ Back", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onPressButton(IrButton.HOME) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("🏠 Home", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onPressButton(IrButton.MENU) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("☰ Menu", fontSize = 12.sp)
                        }
                    }

                    // Volume & Channel
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onPressButton(IrButton.VOL_DOWN) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("🔉 Vol -", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onPressButton(IrButton.VOL_UP) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("🔊 Vol +", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onPressButton(IrButton.CH_DOWN) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("CH -", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onPressButton(IrButton.CH_UP) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("CH +", fontSize = 12.sp)
                        }
                    }

                    // Media & Settings
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onPressButton(IrButton.REW) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("⏪", fontSize = 13.sp)
                        }
                        OutlinedButton(onClick = { onPressButton(IrButton.PLAY_PAUSE) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("⏯", fontSize = 13.sp)
                        }
                        OutlinedButton(onClick = { onPressButton(IrButton.FWD) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                            Text("⏩", fontSize = 13.sp)
                        }
                        if (!useIr) {
                            OutlinedButton(onClick = onOpenSettings, enabled = canControl, modifier = Modifier.weight(1f)) {
                                Text("⚙", fontSize = 13.sp)
                            }
                        }
                    }

                    // Toggle Numpad
                    TextButton(onClick = { showNumpad = !showNumpad }) {
                        Text(if (showNumpad) "Sembunyikan Tombol Angka ▲" else "Tampilkan Tombol Angka (0-9) ▼", fontSize = 12.sp, color = Color(0xFF80CBC4))
                    }

                    if (showNumpad) {
                        val rows = listOf(
                            listOf(IrButton.NUM_1, IrButton.NUM_2, IrButton.NUM_3),
                            listOf(IrButton.NUM_4, IrButton.NUM_5, IrButton.NUM_6),
                            listOf(IrButton.NUM_7, IrButton.NUM_8, IrButton.NUM_9)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            rows.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    row.forEach { btn ->
                                        OutlinedButton(onClick = { onPressButton(btn) }, enabled = canControl, modifier = Modifier.weight(1f)) {
                                            Text(btn.label, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { onPressButton(IrButton.NUM_0) }, enabled = canControl, modifier = Modifier.width(110.dp)) {
                                    Text("0", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ADB Keyboard Text Input
        if (!useIr) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2427)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("KETIK TEKS KE TV (ADB)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF65D6B0))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = remoteText,
                                onValueChange = onRemoteTextChange,
                                label = { Text("Masukkan teks pencarian...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            Button(onClick = onSendText, enabled = canControl && remoteText.isNotBlank()) {
                                Text("Kirim")
                            }
                        }
                    }
                }
            }
        }
    }
}
