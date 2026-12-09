package com.awracyber.play.presentation.settings

import androidx.compose.material3.MaterialTheme
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.widget.Toast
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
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
import com.awracyber.play.presentation.theme.AppColorTheme
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberPink
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.CyberSurfaceElevated
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary
import kotlin.math.roundToInt

private enum class SettingsTab(val title: String) {
    AKUN("Akun"),
    EQUALIZER("Equalizer"),
    LYRICS("Lyrics"),
    UPDATE("Update")
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
    val pendingUpdate by viewModel.pendingUpdate.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(SettingsTab.AKUN) }
    var cacheClearedMsg by remember { mutableStateOf(false) }
    var activeAuthProvider by remember { mutableStateOf<AuthProvider?>(null) }
    var showLacunaEditor by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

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
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 14.dp)
    ) {
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = CyberBackground,
            contentColor = NeonCyan,
            edgePadding = 12.dp
        ) {
            SettingsTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                Tab(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    text = {
                        Text(
                            text = tab.title,
                            color = if (selected) NeonCyan else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                SettingsTab.AKUN -> {
                    // 3 Color Themes Selector
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Tema Warna NexSpin (3 Pilihan)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppColorTheme.entries) { theme ->
                                val selected = settings.appThemeName == theme.name
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setAppThemeName(theme.name) },
                                    label = { Text(theme.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = theme.primary.copy(alpha = 0.25f),
                                        selectedLabelColor = theme.primary,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        selectedBorderColor = theme.primary
                                    )
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Login Akun & API Key",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        // YouTube Google Login
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("YouTube", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    if (settings.youtubeLoggedIn) "Terhubung dengan Google" else "Mode Akun Tamu",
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
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Text("Login Google", color = TextPrimary)
                                }
                            }
                        }

                        // JOOX Login
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("JOOX Indonesia", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    if (settings.jooxLoggedIn) "Terhubung" else "Belum login",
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
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Login JOOX", color = CyberBackground, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Spotify Login
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Spotify", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    if (settings.spotifyLoggedIn) "Terhubung" else "Mode Akun Tamu",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (settings.spotifyLoggedIn) Color(0xFF1DB954) else TextSecondary
                                )
                            }
                            if (settings.spotifyLoggedIn) {
                                Button(
                                    onClick = {
                                        CookieManager.getInstance().removeAllCookies(null)
                                        viewModel.setSpotifyAuth(false, "")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberPink)
                                ) {
                                    Text("Logout", color = TextPrimary)
                                }
                            } else {
                                Button(
                                    onClick = { activeAuthProvider = AuthProvider.SPOTIFY },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954))
                                ) {
                                    Text("Login Spotify", color = CyberBackground, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Apple Music Login
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Apple Music", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    if (settings.appleMusicLoggedIn) "Terhubung" else "Mode Akun Tamu",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (settings.appleMusicLoggedIn) Color(0xFFFA243C) else TextSecondary
                                )
                            }
                            if (settings.appleMusicLoggedIn) {
                                Button(
                                    onClick = {
                                        CookieManager.getInstance().removeAllCookies(null)
                                        viewModel.setAppleMusicAuth(false, "")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberPink)
                                ) {
                                    Text("Logout", color = TextPrimary)
                                }
                            } else {
                                Button(
                                    onClick = { activeAuthProvider = AuthProvider.APPLE_MUSIC },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFA243C))
                                ) {
                                    Text("Login Apple", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // YouTube Data API v3 Key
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
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Simpan API Key", color = CyberBackground, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Folder Lagu Manual & Tag Editor
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                        "Otomatis scan semua folder musik"
                                    else
                                        "${settings.selectedMusicFolderUris.size} folder dipilih",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Button(
                                onClick = { folderPickerLauncher.launch(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = CyberBackground)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pilih", color = CyberBackground, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (settings.selectedMusicFolderUris.isNotEmpty()) {
                            settings.selectedMusicFolderUris.forEach { uriStr ->
                                val folderLabel = Uri.decode(uriStr).substringAfterLast(':').ifBlank { uriStr }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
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
                                Text("Reset ke Scan Otomatis", color = MaterialTheme.colorScheme.secondary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tag Editor (Lacuna.fm)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Edit ID3 tag MP3 lengkap", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Button(
                                onClick = { showLacunaEditor = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Buka", color = TextPrimary)
                            }
                        }
                    }
                }

                SettingsTab.EQUALIZER -> {
                    // Efek Audio Hi-Fi (JetAudio Style)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Efek Audio Hi-Fi (JetAudio Style)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("X-Bass, X-Wide Stereo, AGC Gain & Space Reverb", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("X-Bass", color = TextPrimary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
                            Slider(
                                value = settings.bassBoostStrength.toFloat(),
                                onValueChange = { viewModel.updateDspEffects(bassStrength = it.roundToInt()) },
                                valueRange = 0f..1000f,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.secondary, inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier.weight(1f)
                            )
                            Text("${settings.bassBoostStrength / 10}%", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(40.dp))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("X-Wide", color = TextPrimary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
                            Slider(
                                value = settings.virtualizerStrength.toFloat(),
                                onValueChange = { viewModel.updateDspEffects(virtualizerStrength = it.roundToInt()) },
                                valueRange = 0f..1000f,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.secondary, inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier.weight(1f)
                            )
                            Text("${settings.virtualizerStrength / 10}%", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(40.dp))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("AGC Gain", color = TextPrimary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
                            Slider(
                                value = settings.loudnessGainMb.toFloat(),
                                onValueChange = { viewModel.updateDspEffects(loudnessMb = it.roundToInt()) },
                                valueRange = 0f..1000f,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.secondary, inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier.weight(1f)
                            )
                            Text("+${settings.loudnessGainMb / 100}dB", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(40.dp))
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
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    // Equalizer 10-Band + 15 Presets
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Equalizer 10-Band", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "Preset aktif: ${settings.eqPresetName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = settings.eqEnabled,
                                onCheckedChange = viewModel::setEqEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CyberBackground,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Saved Custom Manual Presets + Built-in 15 Presets
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(settings.savedCustomEqPresets) { custom ->
                                val selected = settings.eqPresetName == custom.name
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.selectEqPreset(
                                            com.awracyber.play.presentation.player.EqPreset(custom.name, custom.bandsDb)
                                        )
                                    },
                                    label = { Text("★ ${custom.name}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.28f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = TextPrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = NeonPurple,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            items(viewModel.eqPresets) { preset ->
                                val selected = settings.eqPresetName == preset.name
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectEqPreset(preset) },
                                    label = { Text(preset.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showSavePresetDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Simpan Preset Manual", color = TextPrimary)
                            }
                            val isCurrentCustom = settings.savedCustomEqPresets.any { it.name == settings.eqPresetName }
                            if (isCurrentCustom) {
                                Button(
                                    onClick = { viewModel.deleteCustomEqPreset(settings.eqPresetName) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberPink)
                                ) {
                                    Text("Hapus Preset", color = TextPrimary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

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
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.secondary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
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
                }

                SettingsTab.LYRICS -> {
                    SettingSwitchCard(
                        title = "Auto Lyric",
                        subtitle = "Muat lirik sinkron (.lrc lokal / LRCLIB) otomatis saat lagu diputar",
                        checked = settings.autoLyricsEnabled,
                        onCheckedChange = viewModel::setAutoLyricsEnabled
                    )

                    SettingSwitchCard(
                        title = "Auto-Play Berikutnya (Play Next)",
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
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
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
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Bersihkan Cache YouTube", color = TextPrimary)
                        }
                        if (cacheClearedMsg) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Cache berhasil dibersihkan.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                SettingsTab.UPDATE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "NexSpin v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Repositori OTA: ${BuildConfig.GITHUB_REPO}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = viewModel::checkGitHubUpdate,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Cek Update GitHub", color = CyberBackground, fontWeight = FontWeight.Bold)
                            }
                            if (pendingUpdate != null) {
                                Button(
                                    onClick = viewModel::installPendingUpdate,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Text("Install v${pendingUpdate?.latestVersion}", color = TextPrimary)
                                }
                            }
                        }
                        updateStatus?.let { status ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Pemutar audio & video lokal berbasis Media3 ExoPlayer dengan NewPipeExtractor, YTDLP, Auto Lyric LRCLIB, Equalizer 10-Band, dan Efek Audio Hi-Fi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    // About NexPlay / NexSpin
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "About NexPlay (NexSpin)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "NexSpin (NexPlay) — Musik & Spirit adalah pemutar audio Hi-Fi & video modern dengan tema Glassmorphism, YouTube Music & JOOX Indonesia, Equalizer 10-Band + Efek Audio JetAudio (X-Bass, X-Wide, AGC, Reverb), Auto Lyric LRCLIB + Floating Lyric 3 baris, serta YTDLP Downloader.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "Engine: Media3 ExoPlayer • NewPipeExtractor • yt-dlp + FFmpeg • Room & Hilt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }

    if (showSavePresetDialog) {
        var presetNameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Simpan Preset Equalizer", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("Nama Preset Manual") },
                    placeholder = { Text("Contoh: Bass Mobil / Headset") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCustomEqPreset(presetNameInput)
                        showSavePresetDialog = false
                        Toast.makeText(context, "Preset '$presetNameInput' disimpan", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Simpan", color = CyberBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Batal", color = TextSecondary)
                }
            }
        )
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
                    AuthProvider.SPOTIFY -> viewModel.setSpotifyAuth(true, cookie)
                    AuthProvider.APPLE_MUSIC -> viewModel.setAppleMusicAuth(true, cookie)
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
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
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
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
