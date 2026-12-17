package com.example.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.ui.library.LibraryScreen
import com.example.ui.main.MainViewModel
import com.example.ui.player.PlayerScreen
import com.example.ui.player.PlayerViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.streams.StreamsScreen
import kotlinx.serialization.Serializable

@Serializable
object LibraryRoute

@Serializable
object StreamsRoute

@Serializable
object SettingsRoute

@Serializable
data class PlayerRoute(
    val videoId: Long = -1L,
    val streamUri: String? = null,
    val streamTitle: String? = null
)

private data class TopDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: Any,
    val tag: String
)

@Composable
fun VPlayAppShell(
    mainViewModel: MainViewModel,
    playerViewModel: PlayerViewModel = viewModel(),
    externalLaunchUri: Uri?,
    onExternalLaunchHandled: () -> Unit,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onPlayerVisibilityChanged: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isPlayerRoute = currentDestination?.hasRoute<PlayerRoute>() == true

    LaunchedEffect(isPlayerRoute) {
        onPlayerVisibilityChanged(isPlayerRoute)
    }

    LaunchedEffect(externalLaunchUri) {
        if (externalLaunchUri != null) {
            navController.navigate(
                PlayerRoute(
                    videoId = -1L,
                    streamUri = externalLaunchUri.toString(),
                    streamTitle = externalLaunchUri.lastPathSegment
                )
            )
            onExternalLaunchHandled()
        }
    }

    val libraryState by mainViewModel.libraryUiState.collectAsStateWithLifecycle()
    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                mainViewModel.importLocalVideos(uris, takePersistable = false) { firstId ->
                    navController.navigate(PlayerRoute(videoId = firstId))
                }
            }
        }
    )

    val allFormatsDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                mainViewModel.importLocalVideos(uris, takePersistable = true) { firstId ->
                    navController.navigate(PlayerRoute(videoId = firstId))
                }
            }
        }
    )

    val topDestinations = listOf(
        TopDestination(
            labelRes = R.string.nav_library,
            selectedIcon = Icons.Rounded.VideoLibrary,
            unselectedIcon = Icons.Outlined.VideoLibrary,
            route = LibraryRoute,
            tag = "nav_library"
        ),
        TopDestination(
            labelRes = R.string.nav_streams,
            selectedIcon = Icons.Rounded.Public,
            unselectedIcon = Icons.Outlined.Public,
            route = StreamsRoute,
            tag = "nav_streams"
        ),
        TopDestination(
            labelRes = R.string.nav_settings,
            selectedIcon = Icons.Rounded.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            route = SettingsRoute,
            tag = "nav_settings"
        )
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && !isPlayerRoute

        Scaffold(
            contentWindowInsets = if (isPlayerRoute) WindowInsets(0) else WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isPlayerRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = when (dest.route) {
                                is LibraryRoute -> currentDestination?.hasRoute<LibraryRoute>() == true
                                is StreamsRoute -> currentDestination?.hasRoute<StreamsRoute>() == true
                                else -> currentDestination?.hasRoute<SettingsRoute>() == true
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = when (dest.route) {
                                is LibraryRoute -> currentDestination?.hasRoute<LibraryRoute>() == true
                                is StreamsRoute -> currentDestination?.hasRoute<StreamsRoute>() == true
                                else -> currentDestination?.hasRoute<SettingsRoute>() == true
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = LibraryRoute
                    ) {
                        composable<LibraryRoute> {
                            LibraryScreen(
                                uiState = libraryState,
                                onPickVideos = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onBrowseAllFormats = {
                                    allFormatsDocumentLauncher.launch(
                                        arrayOf(
                                            "video/*",
                                            "application/x-matroska",
                                            "application/vnd.apple.mpegurl",
                                            "application/dash+xml",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                onOpenStreamsTab = {
                                    navController.navigate(StreamsRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onPlayVideo = { video ->
                                    navController.navigate(PlayerRoute(videoId = video.id))
                                },
                                onToggleFavorite = mainViewModel::toggleFavorite,
                                onDeleteVideo = mainViewModel::deleteVideo,
                                onSelectFilter = mainViewModel::setFilter,
                                onSearchQueryChange = mainViewModel::setSearchQuery
                            )
                        }

                        composable<StreamsRoute> {
                            StreamsScreen(
                                curatedStreams = mainViewModel.curatedTestStreams,
                                savedVideos = libraryState.videos,
                                onPlayStream = { url, title, subtitleUrl, headers ->
                                    mainViewModel.openStreamAndPlay(
                                        url = url,
                                        title = title,
                                        subtitleUrl = subtitleUrl,
                                        headers = headers
                                    ) { savedId ->
                                        navController.navigate(PlayerRoute(videoId = savedId))
                                    }
                                },
                                onPlaySavedVideo = { video ->
                                    navController.navigate(PlayerRoute(videoId = video.id))
                                }
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                preferences = preferences,
                                onThemeModeChange = mainViewModel::setThemeMode,
                                onDynamicColorChange = mainViewModel::setDynamicColor,
                                onDefaultAspectChange = mainViewModel::setDefaultAspectMode,
                                onDefaultSpeedChange = mainViewModel::setDefaultSpeed,
                                onSeekIncrementChange = mainViewModel::setSeekIncrementSec,
                                onAutoResumeChange = mainViewModel::setAutoResume,
                                onGesturesEnabledChange = mainViewModel::setGesturesEnabled,
                                onAutoPipChange = mainViewModel::setAutoEnterPip,
                                onClearHistory = mainViewModel::clearPlaybackHistory
                            )
                        }

                        composable<PlayerRoute> { entry ->
                            val route: PlayerRoute = entry.toRoute()
                            PlayerScreen(
                                playerViewModel = playerViewModel,
                                videoId = route.videoId.takeIf { it > 0L },
                                streamUri = route.streamUri,
                                streamTitle = route.streamTitle,
                                isInPipMode = isInPipMode,
                                onEnterPip = onEnterPip,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
