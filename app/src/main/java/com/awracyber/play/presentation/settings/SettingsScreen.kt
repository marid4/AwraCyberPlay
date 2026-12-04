package com.awracyber.play.presentation.settings

import android.content.Intent
import android.webkit.CookieManager
import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awracyber.play.BuildConfig
import com.awracyber.play.presentation.components.AuthProvider
import com.awracyber.play.presentation.components.GoogleAuthWebViewDialog
import com.awracyber.play.presentation.components.LacunaTagEditorDialog
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberPink
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.CyberSurfaceBorder
import com.awracyber.play.presentation.theme.CyberSurfaceElevated
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
    val pendingUpdate by viewModel.pendingUpdate.collectAsStateWithLifecycle()
    var cacheClearedMsg by remember { mutableStateOf(false) }
    var activeAuthProvider by remember { mutableStateOf<AuthProvider?>(null) }
    var showLacunaEditor by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.addMusicFolderUri(uri.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBackground)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )

        // Login YouTube & JOOX dengan Google
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Akun & Sinkronisasi (Google)", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("YouTube", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        if (settings.youtubeLoggedIn) "Terhubung dengan Google" else "Belum login",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (settings.youtubeLoggedIn) NeonCyan else TextSecondary
                    )
                }
                if (settings.youtubeLoggedIn) {
                    Button(
                        onClick = {
                            CookieManager.getInstance().removeAllCookies(null)
                            viewModel.setYouTubeAuth(false, "")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPink)
                    ) {
                        Text("Logout", color = TextPrimary)
                    }
                } else {
                    Button(
                        onClick = { activeAuthProvider = AuthProvider.YOUTUBE },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Login Google", color = TextPrimary)
                    }
                }
            }

            var apiKeyInput by remember(settings.youtubeApiKey) { mutableStateOf(settings.youtubeApiKey) }
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("YouTube Data API v3 Key (Opsional)") },
                placeholder = { Text("Kosongkan untuk YouTube Music Scraper/InnerTube") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    viewModel.setYouTubeApiKey(apiKeyInput)
                    Toast.makeText(context, "API Key YouTube disimpan", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
            ) {
                Text("Simpan API Key", color = CyberBackground, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("JOOX", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        if (settings.jooxLoggedIn) "Terhubung dengan Google" else "Belum login",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (settings.jooxLoggedIn) NeonCyan else TextSecondary
                    )
                }
                if (settings.jooxLoggedIn) {
                    Button(
                        onClick = {
                            CookieManager.getInstance().removeAllCookies(null)
                            viewModel.setJooxAuth(false, "")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPink)
                    ) {
                        Text("Logout", color = TextPrimary)
                    }
                } else {
                    Button(
                        onClick = { activeAuthProvider = AuthProvider.JOOX },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Text("Login Google", color = CyberBackground, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Folder Lagu Manual", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        if (settings.selectedMusicFolderUris.isEmpty())
                            "Otomatis scan semua folder musik perangkat"
                        else
                            "${settings.selectedMusicFolderUris.size} folder dipilih manual",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Button(
                    onClick = { folderPickerLauncher.launch(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = CyberBackground)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pilih", color = CyberBackground, fontWeight = FontWeight.Bold)
                }
            }

            if (settings.selectedMusicFolderUris.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                settings.selectedMusicFolderUris.forEach { uriStr ->
                    val folderLabel = Uri.decode(uriStr).substringAfterLast(':').ifBlank { uriStr }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = folderLabel,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.removeMusicFolderUri(uriStr) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus Folder", tint = CyberPink)
                        }
                    }
                }
                TextButton(onClick = viewModel::clearMusicFolderUris) {
                    Text("Reset ke Scan Otomatis Semua Folder", color = NeonPurple)
                }
            }
        }

        SettingSwitchCard(
            title = "Auto Lyric",
            subtitle = "Muat lirik sinkron (.lrc lokal / LRCLIB) otomatis saat lagu diputar",
            checked = settings.autoLyricsEnabled,
            onCheckedChange = viewModel::setAutoLyricsEnabled
        )

        // JetAudio Hi-Fi Audio Effects (X-Bass, X-Wide, AGC/Crystalizer, Reverb)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Efek Audio Hi-Fi (JetAudio Style)", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)
            Text("X-Bass, X-Wide Stereo, AGC Gain & Space Reverb", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

            // X-Bass (BassBoost)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("X-Bass", color = TextPrimary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
                Slider(
                    value = settings.bassBoostStrength.toFloat(),
                    onValueChange = { viewModel.updateDspEffects(bassStrength = it.roundToInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonPurple, inactiveTrackColor = CyberSurfaceBorder),
                    modifier = Modifier.weight(1f)
                )
                Text("${settings.bassBoostStrength / 10}%", color = NeonCyan, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(40.dp))
            }

            // X-Wide (Virtualizer)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("X-Wide", color = TextPrimary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
                Slider(
                    value = settings.virtualizerStrength.toFloat(),
                    onValueChange = { viewModel.updateDspEffects(virtualizerStrength = it.roundToInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonPurple, inactiveTrackColor = CyberSurfaceBorder),
                    modifier = Modifier.weight(1f)
                )
                Text("${settings.virtualizerStrength / 10}%", color = NeonCyan, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(40.dp))
            }

            // AGC / Loudness Gain
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("AGC Gain", color = TextPrimary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
                Slider(
                    value = settings.loudnessGainMb.toFloat(),
                    onValueChange = { viewModel.updateDspEffects(loudnessMb = it.roundToInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonPurple, inactiveTrackColor = CyberSurfaceBorder),
                    modifier = Modifier.weight(1f)
                )
                Text("+${settings.loudnessGainMb / 100}dB", color = NeonCyan, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(40.dp))
            }

            Text("Reverb / Akustik Ruang", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(viewModel.reverbPresets) { (id, label) ->
                    val selected = settings.reverbPreset == id
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateDspEffects(reverbPreset = id) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = NeonCyan,
                            containerColor = CyberSurfaceElevated,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = NeonCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Equalizer 10-Band", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Preset aktif: ${settings.eqPresetName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonCyan
                    )
                }
                Switch(
                    checked = settings.eqEnabled,
                    onCheckedChange = viewModel::setEqEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyberBackground,
                        checkedTrackColor = NeonCyan
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(viewModel.eqPresets) { preset ->
                    val selected = settings.eqPresetName == preset.name
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectEqPreset(preset) },
                        label = { Text(preset.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = NeonCyan,
                            containerColor = CyberSurfaceElevated,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CyberSurfaceBorder,
                            selectedBorderColor = NeonCyan
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            viewModel.eqBandLabels.forEachIndexed { index, label ->
                val db = settings.eqBandLevelsDb.getOrElse(index) { 0 }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.width(48.dp)
                    )
                    Slider(
                        value = db.toFloat(),
                        onValueChange = { viewModel.updateEqBand(index, it.roundToInt()) },
                        valueRange = -12f..12f,
                        enabled = settings.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonPurple,
                            inactiveTrackColor = CyberSurfaceBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${if (db > 0) "+" else ""}${db}dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (settings.eqEnabled) NeonCyan else TextSecondary,
                        modifier = Modifier.width(42.dp)
                    )
                }
            }
        }

        SettingSwitchCard(
            title = "Auto-Play Berikutnya",
            subtitle = "Lanjutkan ke item berikutnya di antrean secara otomatis",
            checked = settings.autoPlayNext,
            onCheckedChange = viewModel::setAutoPlayNext
        )

        SettingSwitchCard(
            title = "Scraper Khusus Wi-Fi",
            subtitle = "Batasi pengambilan metadata YouTube hanya saat terhubung Wi-Fi",
            checked = settings.wifiOnlyScraper,
            onCheckedChange = viewModel::setWifiOnlyScraper
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text("Cache Scraper YouTube", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Kedaluwarsa cache saat ini: ${settings.cacheExpiryMinutes} menit",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.clearYouTubeCache()
                    cacheClearedMsg = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
            ) {
                Text("Bersihkan Cache YouTube", color = TextPrimary)
            }
            if (cacheClearedMsg) {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Cache berhasil dibersihkan.", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text("AwraCyberPlay v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = viewModel::checkGitHubUpdate,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) {
                    Text("Cek Update GitHub", color = CyberBackground, fontWeight = FontWeight.Bold)
                }
                if (pendingUpdate != null) {
                    Button(
                        onClick = viewModel::installPendingUpdate,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Install v${pendingUpdate?.latestVersion}", color = TextPrimary)
                    }
                }
            }
            updateStatus?.let { status ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(status, color = NeonCyan, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Pemutar audio & video lokal berbasis Media3 ExoPlayer dengan NewPipeExtractor, Auto Lyric, Equalizer 10-Band, dan modul YouTube Scraper modular.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }

    if (showLacunaEditor) {
        LacunaTagEditorDialog(onDismiss = { showLacunaEditor = false })
    }

    activeAuthProvider?.let { provider ->
        GoogleAuthWebViewDialog(
            provider = provider,
            onAuthSuccess = { cookie ->
                when (provider) {
                    AuthProvider.YOUTUBE -> viewModel.setYouTubeAuth(true, cookie)
                    AuthProvider.JOOX -> viewModel.setJooxAuth(true, cookie)
                }
                Toast.makeText(context, "${provider.title} berhasil!", Toast.LENGTH_SHORT).show()
                activeAuthProvider = null
            },
            onDismiss = { activeAuthProvider = null }
        )
    }
}

@Composable
private fun SettingSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberSurface)
            .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CyberBackground,
                checkedTrackColor = NeonCyan
            )
        )
    }
}
