package com.awracyber.play.presentation.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.awracyber.play.presentation.components.MiniPlayerBar
import com.awracyber.play.presentation.home.HomeScreen
import com.awracyber.play.presentation.library.LibraryScreen
import com.awracyber.play.presentation.player.FullPlayerScreen
import com.awracyber.play.presentation.playlist.PlaylistDetailScreen
import com.awracyber.play.presentation.player.PlaybackManager
import com.awracyber.play.presentation.search.SearchScreen
import com.awracyber.play.presentation.settings.SettingsScreen
import com.awracyber.play.presentation.ytdlp.YtdlpScreen
import com.awracyber.play.presentation.theme.CyberBackground
import com.awracyber.play.presentation.theme.CyberSurface
import com.awracyber.play.presentation.theme.CyberSurfaceElevated
import com.awracyber.play.presentation.theme.NeonCyan
import com.awracyber.play.presentation.theme.NeonPurple
import com.awracyber.play.presentation.theme.TextPrimary
import com.awracyber.play.presentation.theme.TextSecondary
import kotlin.math.roundToInt

sealed class AwraRoute(val route: String, val label: String, val icon: ImageVector?) {
    data object Home : AwraRoute("home", "Home", Icons.Default.Home)
    data object Library : AwraRoute("library", "Library", Icons.Default.LibraryMusic)
    data object Search : AwraRoute("search", "Search", Icons.Default.Search)
    data object Ytdlp : AwraRoute("ytdlp", "YTDLP", Icons.Default.Download)
    data object Settings : AwraRoute("settings", "Settings", Icons.Default.Settings)
    data object Player : AwraRoute("player", "Player", null)
    data object PlaylistDetail : AwraRoute("playlist_detail", "Playlist", null)
}

@Composable
fun AwraMainShell(
    playbackManager: PlaybackManager,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onExitApp: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val playbackState by playbackManager.uiState.collectAsStateWithLifecycle()

    val bottomItems = listOf(AwraRoute.Home, AwraRoute.Library, AwraRoute.Ytdlp, AwraRoute.Search, AwraRoute.Settings)
    val showChrome = !isInPipMode && currentRoute != AwraRoute.Player.route
    var showExitDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = CyberBackground,
            bottomBar = {
                if (showChrome) {
                    Column {
                        playbackState.currentItem?.let { current ->
                            MiniPlayerBar(
                                item = current,
                                isPlaying = playbackState.isPlaying,
                                positionMs = playbackState.positionMs,
                                durationMs = playbackState.durationMs,
                                onTogglePlayPause = playbackManager::togglePlayPause,
                                onNext = playbackManager::skipNext,
                                onOpenFullPlayer = { navController.navigate(AwraRoute.Player.route) }
                            )
                        }
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            bottomItems.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(AwraRoute.Home.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        dest.icon?.let { Icon(it, contentDescription = dest.label) }
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = NeonPurple.copy(alpha = 0.24f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                            NavigationBarItem(
                                selected = false,
                                onClick = { showExitDialog = true },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.PowerSettingsNew,
                                        contentDescription = "Exit"
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Exit",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    unselectedIconColor = MaterialTheme.colorScheme.error,
                                    unselectedTextColor = MaterialTheme.colorScheme.error
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (!showChrome) androidx.compose.foundation.layout.PaddingValues(0.dp) else innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = AwraRoute.Home.route,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() }
                ) {
                    composable(AwraRoute.Home.route) {
                        HomeScreen(
                            onNavigateToSearch = { navController.navigate(AwraRoute.Search.route) },
                            onOpenPlayer = { navController.navigate(AwraRoute.Player.route) },
                            onOpenPlaylist = { navController.navigate(AwraRoute.PlaylistDetail.route) }
                        )
                    }
                    composable(AwraRoute.Library.route) {
                        LibraryScreen(
                            onOpenPlayer = { navController.navigate(AwraRoute.Player.route) }
                        )
                    }
                    composable(AwraRoute.Search.route) {
                        SearchScreen(
                            onOpenPlayer = { navController.navigate(AwraRoute.Player.route) },
                            onOpenPlaylist = { navController.navigate(AwraRoute.PlaylistDetail.route) }
                        )
                    }
                    composable(AwraRoute.Ytdlp.route) {
                        YtdlpScreen(
                            onOpenPlayer = { navController.navigate(AwraRoute.Player.route) }
                        )
                    }
                    composable(AwraRoute.Settings.route) {
                        SettingsScreen()
                    }
                    composable(AwraRoute.Player.route) {
                        FullPlayerScreen(
                            isInPipMode = isInPipMode,
                            onBack = { navController.popBackStack() },
                            onEnterPip = onEnterPip
                        )
                    }
                    composable(AwraRoute.PlaylistDetail.route) {
                        PlaylistDetailScreen(
                            onBack = { navController.popBackStack() },
                            onOpenPlayer = { navController.navigate(AwraRoute.Player.route) }
                        )
                    }
                }
            }
        }

        if (showExitDialog) {
            AlertDialog(
                onDismissRequest = { showExitDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = "Keluar dari NexSpin?",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Pemutaran audio/video dan layanan latar belakang akan dihentikan. Yakin ingin menutup aplikasi?",
                        color = TextPrimary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitDialog = false
                            onExitApp()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Keluar", color = TextPrimary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExitDialog = false }) {
                        Text("Batal", color = TextSecondary)
                    }
                }
            )
        }
    }
}
