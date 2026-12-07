package com.awracyber.play.presentation.player

import androidx.compose.material3.MaterialTheme
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.ActivityInfo
import android.os.Build
import android.provider.Settings
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.awracyber.play.domain.model.RepeatModeOption
import com.awracyber.play.presentation.components.LacunaTagEditorDialog
import com.awracyber.play.presentation.player.service.FloatingLyricsService
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberPink
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.CyberSurfaceElevated
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary
import com.awracyber.play.util.TimeFormatters
import kotlinx.coroutines.launch

@Composable
fun FullPlayerScreen(
    isInPipMode: Boolean = false,
    onBack: () -> Unit,
    onEnterPip: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val controller by viewModel.controllerFlow.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val item = state.currentItem

    var showSpeedMenu by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showEditTagDialog by remember { mutableStateOf(false) }
    var showLacunaEditor by remember { mutableStateOf(false) }
    var isExpandedVideo by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }

    LaunchedEffect(downloadState.message) {
        downloadState.message?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearDownloadMessage()
        }
    }

    // Immersive fullscreen: starts in current orientation (portrait) and follows device auto-rotate
    DisposableEffect(isExpandedVideo) {
        val activity = context as? Activity
        if (activity != null) {
            val window = activity.window
            val controllerCompat = WindowCompat.getInsetsController(window, window.decorView)
            if (isExpandedVideo) {
                controllerCompat.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controllerCompat.hide(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
            } else {
                controllerCompat.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            if (isExpandedVideo && activity != null) {
                val controllerCompat = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                controllerCompat.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Keep screen awake ONLY when playing video; allow screen sleep / battery saver on MP3/audio
    val keepScreenAwake = item?.isVideo == true && state.isPlaying
    DisposableEffect(keepScreenAwake) {
        val activity = context as? Activity
        if (activity != null) {
            if (keepScreenAwake) {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // In PiP mode, render pure edge-to-edge video frame with zero UI chrome
    if (isInPipMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val videoId = item?.videoId
            if (item?.isRemote == true && !videoId.isNullOrBlank() && state.useEmbedFallback) {
                YouTubeEmbedPlayer(
                    videoId = videoId,
                    isPlaying = state.isPlaying,
                    playbackSpeed = state.playbackSpeed,
                    showOverlayToggle = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (controller != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = controller
                            useController = false
                        }
                    },
                    update = { view ->
                        view.player = controller
                        view.useController = false
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Ambient artwork glass backdrop
        if (!isExpandedVideo && !item?.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = item?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isExpandedVideo) {
                        Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC0D101E),
                                Color(0xE0090B14),
                                Color(0xF507080F)
                            )
                        )
                    }
                )
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isExpandedVideo) Modifier
                else Modifier.statusBarsPadding().navigationBarsPadding()
            )
            .padding(
                horizontal = if (isExpandedVideo) 0.dp else 20.dp,
                vertical = if (isExpandedVideo) 0.dp else 10.dp
            )
    ) {
        if (!isExpandedVideo) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close", tint = TextPrimary)
                }
                Text(
                    text = "NOW PLAYING",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row {
                    if (item?.isVideo == true) {
                        IconButton(onClick = { isExpandedVideo = true }) {
                            Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onEnterPip) {
                            Icon(Icons.Default.PictureInPictureAlt, contentDescription = "PiP", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(Icons.Default.Lyrics, contentDescription = "Lyrics", tint = if (showLyrics) NeonCyan else TextPrimary)
                    }
                    IconButton(onClick = { showQueueDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue", tint = TextPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        if (!isExpandedVideo) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isSongSelected = state.isAudioOnlyMode || item?.isVideo != true
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSongSelected) NeonCyan else Color.Transparent)
                            .clickable { viewModel.setAudioOnlyMode(true) }
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Lagu",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSongSelected) CyberBackground else TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (!isSongSelected) NeonPurple else Color.Transparent)
                            .clickable { viewModel.setAudioOnlyMode(false) }
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Video",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        val videoContainerModifier = if (isExpandedVideo) {
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (item?.isVideo == true) 16f / 9f else 1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), NeonCyan.copy(alpha = 0.4f), NeonPurple.copy(alpha = 0.25f))), RoundedCornerShape(20.dp))
        }

        Box(
            modifier = videoContainerModifier,
            contentAlignment = Alignment.Center
        ) {
            val videoId = item?.videoId
            if (showLyrics && !isExpandedVideo) {
                val listState = rememberLazyListState()
                val lines = state.lyricsResult?.lines.orEmpty()
                val activeIdx = remember(state.positionMs, lines) {
                    lines.indexOfLast { it.timeMs <= state.positionMs }.coerceAtLeast(0)
                }
                LaunchedEffect(activeIdx, lines.size) {
                    if (lines.isNotEmpty() && activeIdx in lines.indices) {
                        listState.animateScrollToItem(activeIdx)
                    }
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // SoundCloud-style dimmed artwork backdrop
                    if (!item?.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item?.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        CyberBackground.copy(alpha = 0.88f),
                                        CyberSurface.copy(alpha = 0.92f),
                                        CyberBackground.copy(alpha = 0.95f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            state.isLoadingLyrics -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            lines.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Lirik tidak ditemukan", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Otomatis mencari di Local (.lrc), LRCLIB, NetEase, Lyrics.ovh & Lyrist.",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            else -> Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(NeonPurple.copy(alpha = 0.22f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = state.lyricsResult?.source.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val saved = viewModel.playbackManager.downloadCurrentLyrics()
                                                Toast.makeText(
                                                    context,
                                                    if (saved != null) "Lirik disimpan: $saved" else "Gagal menyimpan lirik",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = "Download Lirik", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyColumn(
                                    state = listState,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    itemsIndexed(lines) { idx, line ->
                                        val active = state.lyricsResult?.isSynced == true && idx == activeIdx
                                        Text(
                                            text = line.text,
                                            style = if (active) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                                            color = if (active) NeonCyan else TextPrimary.copy(alpha = 0.42f),
                                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (state.isExtractingStream) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (!item?.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item?.thumbnailUrl,
                            contentDescription = item?.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Memuat stream native...", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            } else if (!state.isAudioOnlyMode && item?.isRemote == true && !videoId.isNullOrBlank() && state.useEmbedFallback) {
                Box(modifier = Modifier.fillMaxSize()) {
                    YouTubeEmbedPlayer(
                        videoId = videoId,
                        isPlaying = state.isPlaying,
                        playbackSpeed = state.playbackSpeed,
                        showOverlayToggle = !isExpandedVideo,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!isExpandedVideo) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberBackground.copy(alpha = 0.78f))
                                .border(1.dp, NeonPurple.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .clickable { viewModel.playbackManager.retryNativeStream() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Embed Fallback • Retry Native",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else if (!state.isAudioOnlyMode && item?.isVideo == true && controller != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = controller
                            useController = true
                        }
                    },
                    update = { view ->
                        view.player = controller
                        view.useController = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!item?.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item?.thumbnailUrl,
                    contentDescription = item?.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Audiotrack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(72.dp)
                )
            }

            if (isExpandedVideo) {
                IconButton(
                    onClick = { isExpandedVideo = false },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(CyberBackground.copy(alpha = 0.72f))
                ) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = "Exit Fullscreen",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (isExpandedVideo) return@Column

        Spacer(modifier = Modifier.height(14.dp))

        // Title + Edit Tag + Favorite
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item?.title ?: "Belum ada media dipilih",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item?.artistOrChannel.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item != null) {
                IconButton(onClick = { showEditTagDialog = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Tag", tint = TextSecondary)
                }
                val isFav = item.id in favoriteIds
                IconButton(onClick = { viewModel.toggleFavorite(item) }) {
                    Icon(
                        imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) CyberPink else TextSecondary
                    )
                }
            }
        }

        // Action Row: Share Medsos, Shortcut YTDL, Mini Lyric Float, Download Lyric
        if (item != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Share ke Medsos
                ActionPill(
                    icon = Icons.Default.Share,
                    label = "Share",
                    onClick = {
                        val shareText = if (item.isRemote) {
                            "${item.title} - ${item.artistOrChannel}\n${item.mediaUri}"
                        } else {
                            "Mendengarkan ${item.title} - ${item.artistOrChannel} di NexSpin"
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, item.title)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Bagikan ke Medsos"))
                    }
                )

                // Eksekusi langsung download Audio/Video via YTDLP
                if (item.isRemote) {
                    val dlAudio = state.isAudioOnlyMode || !item.isVideo
                    val dlLabel = when {
                        downloadState.isDownloading -> "${(downloadState.progress * 100).toInt()}%"
                        dlAudio -> "DL MP3"
                        else -> "DL MP4"
                    }
                    ActionPill(
                        icon = Icons.Default.Download,
                        label = dlLabel,
                        highlighted = downloadState.isDownloading,
                        onClick = { viewModel.downloadCurrentMedia(item, audioOnly = dlAudio) }
                    )
                }

                // System Overlay Floating Lyric (stays visible when minimized)
                ActionPill(
                    icon = Icons.Default.Lyrics,
                    label = if (state.showFloatingLyrics) "Float ON" else "Floating Lyric",
                    highlighted = state.showFloatingLyrics,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                            Toast.makeText(context, "Izinkan 'Tampilkan di atas aplikasi lain' untuk Floating Lyric", Toast.LENGTH_LONG).show()
                            val overlayIntent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(overlayIntent)
                        } else {
                            val nextState = !state.showFloatingLyrics
                            viewModel.playbackManager.setFloatingLyricsVisible(nextState)
                            val svcIntent = Intent(context, FloatingLyricsService::class.java)
                            if (nextState) {
                                context.startService(svcIntent)
                            } else {
                                context.stopService(svcIntent)
                            }
                        }
                    }
                )

                // Download Lyric
                if (state.lyricsResult != null) {
                    ActionPill(
                        icon = Icons.Default.Download,
                        label = "DL Lirik",
                        onClick = {
                            scope.launch {
                                val saved = viewModel.playbackManager.downloadCurrentLyrics()
                                Toast.makeText(
                                    context,
                                    if (saved != null) "Lirik disimpan: $saved" else "Gagal menyimpan lirik",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        val maxDur = state.durationMs.coerceAtLeast(1L)
        Slider(
            value = state.positionMs.coerceIn(0L, maxDur).toFloat(),
            onValueChange = { viewModel.playbackManager.seekTo(it.toLong()) },
            enabled = !state.useEmbedFallback,
            valueRange = 0f..maxDur.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(TimeFormatters.formatDuration(state.positionMs), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(
                text = if (state.useEmbedFallback && item != null) item.durationText else TimeFormatters.formatDuration(state.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = viewModel.playbackManager::toggleShuffle) {
                Icon(
                    Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (state.shuffleEnabled) NeonCyan else TextSecondary
                )
            }
            IconButton(onClick = viewModel.playbackManager::skipPrevious, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(34.dp))
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NeonPurple, NeonCyan)))
                    .clickable(onClick = viewModel.playbackManager::togglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = CyberBackground,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(onClick = viewModel.playbackManager::skipNext, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = viewModel.playbackManager::cycleRepeatMode) {
                val icon = if (state.repeatMode == RepeatModeOption.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                val tint = if (state.repeatMode != RepeatModeOption.OFF) NeonCyan else TextSecondary
                Icon(icon, contentDescription = "Repeat", tint = tint)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(onClick = { showSpeedMenu = true }) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${state.playbackSpeed}x", color = TextPrimary)
                }
                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        DropdownMenuItem(
                            text = { Text("${speed}x") },
                            onClick = {
                                viewModel.playbackManager.setPlaybackSpeed(speed)
                                showSpeedMenu = false
                            }
                        )
                    }
                }
            }

            Box {
                val timerText = if (state.sleepTimerRemainingMs > 0L) {
                    "Sleep: ${TimeFormatters.formatDuration(state.sleepTimerRemainingMs)}"
                } else {
                    "Sleep Timer"
                }
                TextButton(onClick = { showTimerMenu = true }) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(timerText, color = TextPrimary)
                }
                DropdownMenu(expanded = showTimerMenu, onDismissRequest = { showTimerMenu = false }) {
                    listOf(0 to "Matikan", 15 to "15 Menit", 30 to "30 Menit", 45 to "45 Menit", 60 to "60 Menit").forEach { (min, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                viewModel.playbackManager.startSleepTimer(min)
                                showTimerMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
    }

    if (showEditTagDialog && item != null) {
        var titleInput by remember(item.id) { mutableStateOf(item.title) }
        var artistInput by remember(item.id) { mutableStateOf(item.artistOrChannel) }
        var coverInput by remember(item.id) { mutableStateOf(item.thumbnailUrl.orEmpty()) }
        val coverPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                coverInput = uri.toString()
            }
        }
        AlertDialog(
            onDismissRequest = { showEditTagDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit Tag & Cover Album", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (coverInput.isNotBlank()) {
                                AsyncImage(
                                    model = coverInput,
                                    contentDescription = "Cover Album",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Button(
                            onClick = { coverPicker.launch(arrayOf("image/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Pilih Cover Album", color = TextPrimary)
                        }
                    }
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Judul Lagu / Video") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = artistInput,
                        onValueChange = { artistInput = it },
                        label = { Text("Artis / Channel") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = coverInput,
                        onValueChange = { coverInput = it },
                        label = { Text("URL / URI Cover Album") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.playbackManager.updateTrackTags(item, titleInput, artistInput, coverInput)
                        showEditTagDialog = false
                        Toast.makeText(context, "Tag & cover album diperbarui", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Simpan", color = CyberBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showEditTagDialog = false
                        showLacunaEditor = true
                    }) {
                        Text("Lacuna.fm", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showEditTagDialog = false }) {
                        Text("Batal", color = TextSecondary)
                    }
                }
            }
        )
    }

    if (showLacunaEditor) {
        LacunaTagEditorDialog(onDismiss = { showLacunaEditor = false })
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Antrean Putar (${state.queue.size})", color = TextPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(state.queue) { idx, qItem ->
                        val active = idx == state.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) NeonPurple.copy(alpha = 0.2f) else CyberBackground)
                                .clickable {
                                    viewModel.playbackManager.playMedia(qItem, state.queue)
                                    showQueueDialog = false
                                }
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. ${qItem.title}",
                                color = if (active) NeonCyan else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) {
                    Text("Tutup", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) NeonCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(
                1.dp,
                if (highlighted) NeonCyan else Color.White.copy(alpha = 0.22f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = if (highlighted) NeonCyan else TextPrimary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (highlighted) MaterialTheme.colorScheme.primary else TextPrimary, maxLines = 1, softWrap = false)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbedPlayer(
    videoId: String,
    isPlaying: Boolean,
    playbackSpeed: Float,
    showOverlayToggle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var useMobileWeb by remember(videoId) { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.userAgentString = settings.userAgentString.replace("; wv", "")
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) return
                    customFullscreenCallback?.onCustomViewHidden()
                    customFullscreenView = view
                    customFullscreenCallback = callback
                }

                override fun onHideCustomView() {
                    customFullscreenCallback?.onCustomViewHidden()
                    customFullscreenView = null
                    customFullscreenCallback = null
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    if (url.startsWith("intent:") || url.startsWith("vnd.youtube:")) {
                        return true
                    }
                    return false
                }
            }
        }
    }

    LaunchedEffect(videoId, useMobileWeb) {
        if (useMobileWeb) {
            webView.loadUrl("https://m.youtube.com/watch?v=$videoId")
        } else {
            val embedUrl = "https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1&fs=1&rel=0&modestbranding=1&enablejsapi=1"
            webView.loadUrl(embedUrl, mapOf("Referer" to "https://www.youtube.com/"))
        }
    }

    LaunchedEffect(isPlaying) {
        val js = if (isPlaying) {
            "var v=document.querySelector('video'); if(v){v.play();}"
        } else {
            "var v=document.querySelector('video'); if(v){v.pause();}"
        }
        webView.evaluateJavascript(js, null)
    }

    LaunchedEffect(playbackSpeed) {
        webView.evaluateJavascript(
            "var v=document.querySelector('video'); if(v){v.playbackRate=$playbackSpeed;}",
            null
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            customFullscreenCallback?.onCustomViewHidden()
            webView.stopLoading()
            webView.destroy()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )
        if (showOverlayToggle) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyberBackground.copy(alpha = 0.78f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable { useMobileWeb = !useMobileWeb }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (useMobileWeb) "Mode: Web" else "Mode: Embed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    customFullscreenView?.let { fsView ->
        Dialog(
            onDismissRequest = {
                customFullscreenCallback?.onCustomViewHidden()
                customFullscreenView = null
                customFullscreenCallback = null
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
