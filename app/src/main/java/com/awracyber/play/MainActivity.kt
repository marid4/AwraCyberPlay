package com.awracyber.play

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.awracyber.play.data.remote.update.AppUpdateInfo
import com.awracyber.play.data.remote.update.GitHubUpdateChecker
import com.awracyber.play.data.remote.ytdlp.YtdlpManager
import com.awracyber.play.domain.repository.SettingsRepository
import com.awracyber.play.domain.repository.UserSettings
import com.awracyber.play.presentation.components.CyberSplashOverlay
import com.awracyber.play.presentation.navigation.AwraMainShell
import com.awracyber.play.presentation.player.PlaybackManager
import com.awracyber.play.presentation.theme.AwraCyberPlayTheme
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var playbackManager: PlaybackManager

    @Inject
    lateinit var updateChecker: GitHubUpdateChecker

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var ytdlpManager: YtdlpManager

    private var isInPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = getSharedPreferences("awra_crash", Context.MODE_PRIVATE)
        val lastCrash = prefs.getString("last_crash", null)
        if (lastCrash != null) {
            prefs.edit().remove("last_crash").apply()
        }

        setContent {
            val userSettings by settingsRepository.settings.collectAsState(initial = UserSettings())
            AwraCyberPlayTheme(themeName = userSettings.appThemeName) {
                var showSplash by remember { mutableStateOf(true) }
                var crashLog by remember { mutableStateOf(lastCrash) }
                var showFirstInstallStorageDialog by remember { mutableStateOf(false) }
                var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
                var isDownloadingUpdate by remember { mutableStateOf(false) }
                var updateProgress by remember { mutableStateOf(0f) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    val s = settingsRepository.settings.first()
                    if (!s.ytdlpFolderPromptShown) {
                        showFirstInstallStorageDialog = true
                    }
                    updateChecker.checkForUpdate().getOrNull()?.let { info ->
                        availableUpdate = info
                    }
                }
                AwraMainShell(
                    playbackManager = playbackManager,
                    isInPipMode = isInPipMode,
                    onEnterPip = { enterVideoPip() },
                    onExitApp = {
                        playbackManager.pause()
                        stopService(Intent(this@MainActivity, com.awracyber.play.presentation.player.service.FloatingLyricsService::class.java))
                        stopService(Intent(this@MainActivity, com.awracyber.play.presentation.player.service.AwraMediaSessionService::class.java))
                        finishAndRemoveTask()
                    }
                )

                CyberSplashOverlay(
                    visible = showSplash && !isInPipMode,
                    onFinished = { showSplash = false }
                )

                if (showFirstInstallStorageDialog && !showSplash) {
                    var newFolderName by remember { mutableStateOf("AwraCyberPlay") }
                    AlertDialog(
                        onDismissRequest = { },
                        containerColor = CyberSurface,
                        title = { Text("Folder Unduhan YTDLP", color = NeonCyan) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Pilih atau buat folder baru di penyimpanan untuk menyimpan hasil unduhan audio/video YTDLP:",
                                    color = TextPrimary,
                                    fontSize = 13.sp
                                )
                                OutlinedTextField(
                                    value = newFolderName,
                                    onValueChange = { newFolderName = it },
                                    label = { Text("Nama Folder Baru (di Downloads)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val createdPath = ytdlpManager.createNewDownloadFolder(newFolderName)
                                            .getOrElse { ytdlpManager.getOutputDirectory().absolutePath }
                                        settingsRepository.setYtdlpDownloadDir(createdPath)
                                        showFirstInstallStorageDialog = false
                                        Toast.makeText(this@MainActivity, "Folder disimpan: $createdPath", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                            ) {
                                Text("Buat & Gunakan", color = CyberBackground)
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val defPath = ytdlpManager.getOutputDirectory().absolutePath
                                        settingsRepository.setYtdlpDownloadDir(defPath)
                                        showFirstInstallStorageDialog = false
                                    }
                                }
                            ) {
                                Text("Default", color = NeonPurple)
                            }
                        }
                    )
                }

                availableUpdate?.let { info ->
                    AlertDialog(
                        onDismissRequest = { if (!isDownloadingUpdate) availableUpdate = null },
                        containerColor = CyberSurface,
                        title = { Text("Update Tersedia v${info.latestVersion}", color = NeonCyan) },
                        text = {
                            Column {
                                Text(info.releaseNotes.take(400), color = TextPrimary, fontSize = 12.sp)
                                if (isDownloadingUpdate) {
                                    LinearProgressIndicator(progress = { updateProgress })
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                enabled = !isDownloadingUpdate,
                                onClick = {
                                    isDownloadingUpdate = true
                                    scope.launch {
                                        updateChecker.downloadAndInstallApk(info.apkDownloadUrl) { p ->
                                            updateProgress = p
                                        }
                                        isDownloadingUpdate = false
                                        availableUpdate = null
                                    }
                                }
                            ) {
                                Text("Update Sekarang", color = NeonCyan)
                            }
                        },
                        dismissButton = {
                            if (!isDownloadingUpdate) {
                                TextButton(onClick = { availableUpdate = null }) {
                                    Text("Nanti", color = TextSecondary)
                                }
                            }
                        }
                    )
                }

                crashLog?.let { log ->
                    val clipboard = LocalClipboardManager.current
                    AlertDialog(
                        onDismissRequest = { crashLog = null },
                        containerColor = CyberSurface,
                        title = { Text("Laporan Error Terakhir", color = NeonCyan) },
                        text = {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(log, color = TextPrimary, fontSize = 11.sp)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(log))
                                crashLog = null
                            }) {
                                Text("Salin & Tutup", color = NeonCyan)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { crashLog = null }) {
                                Text("Tutup", color = TextSecondary)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    private fun enterVideoPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }
}
