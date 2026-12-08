package com.prism.music.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.prism.music.AppContainer
import com.prism.music.ui.detail.AlbumDetailScreen
import com.prism.music.ui.detail.ArtistDetailScreen
import com.prism.music.ui.detail.PlaylistDetailScreen
import com.prism.music.ui.glass.GlassTabBar
import com.prism.music.ui.glass.MiniPlayer
import com.prism.music.ui.home.HomeScreen
import com.prism.music.ui.library.LibraryScreen
import com.prism.music.ui.player.NowPlayingScreen
import com.prism.music.ui.search.SearchScreen
import com.prism.music.ui.settings.SettingsScreen
import com.prism.music.ui.theme.PrismTheme
import com.prism.music.ui.theme.appleAccent
import com.prism.music.util.Accent
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val ALBUM = "album/{albumId}"
    const val ARTIST = "artist/{artistId}"
    const val PLAYLIST = "playlist/{playlistId}"
    const val FAVORITES_ID = -1L

    fun album(id: Long) = "album/$id"
    fun artist(id: Long) = "artist/$id"
    fun playlist(id: Long) = "playlist/$id"
}

/** Root composition: NavHost + glass tab bar + mini player + Now Playing. */
@Composable
fun AppRoot(container: AppContainer) {
    val dark = isSystemInDarkTheme()
    val navController = rememberNavController()
    val connection = container.playerConnection
    val context = LocalContext.current

    val settings by container.settingsStore.settings.collectAsState()
    val library by container.musicRepository.library.collectAsState()
    val currentSong by connection.currentSong.collectAsState()
    val queue by connection.queue.collectAsState()

    var nowPlayingExpanded by rememberSaveable { mutableStateOf(false) }

    // Artwork-adaptive accent color.
    val accent = produceState(appleAccent(dark), currentSong?.artUri, settings.adaptiveAccent, dark) {
        value = if (!settings.adaptiveAccent) {
            appleAccent(dark)
        } else {
            Accent.of(context, currentSong?.artUri, dark)
        }
    }

    PrismTheme(accent = accent.value) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val selectedTab = when (currentRoute) {
            Routes.HOME -> 0
            Routes.LIBRARY -> 1
            Routes.SEARCH -> 2
            Routes.SETTINGS -> 3
            else -> 0
        }

        val hazeState = rememberHazeState()
        val view = LocalView.current
        val activity = context as? Activity

        // Light status bar content in light mode; always light on Now Playing.
        SideEffect {
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view)
                    .isAppearanceLightStatusBars = !(dark || nowPlayingExpanded)
            }
        }

        // Restore the last queue once the library has been scanned.
        LaunchedEffect(library.isLoaded) {
            if (library.isLoaded) connection.tryRestore()
        }

        BackHandler(enabled = nowPlayingExpanded) { nowPlayingExpanded = false }

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState),
                enterTransition = {
                    fadeIn(tween(260, easing = FastOutSlowInEasing)) + scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                    )
                },
                exitTransition = { fadeOut(tween(200, easing = LinearOutSlowInEasing)) },
                popEnterTransition = { fadeIn(tween(260, easing = FastOutSlowInEasing)) },
                popExitTransition = { fadeOut(tween(200, easing = LinearOutSlowInEasing)) },
            ) {
                composable(Routes.HOME) {
                    HomeScreen(container = container, nav = { navController.navigateSingleTop(it) })
                }
                composable(Routes.LIBRARY) {
                    LibraryScreen(container = container, nav = { navController.navigateSingleTop(it) })
                }
                composable(Routes.SEARCH) {
                    SearchScreen(container = container, nav = { navController.navigateSingleTop(it) })
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(container = container)
                }
                composable(
                    route = Routes.ALBUM,
                    arguments = listOf(navArgument("albumId") { type = NavType.LongType }),
                ) { entry ->
                    AlbumDetailScreen(
                        container = container,
                        albumId = entry.arguments?.getLong("albumId") ?: 0L,
                        onBack = { navController.popBackStack() },
                        nav = { navController.navigateSingleTop(it) },
                    )
                }
                composable(
                    route = Routes.ARTIST,
                    arguments = listOf(navArgument("artistId") { type = NavType.LongType }),
                ) { entry ->
                    ArtistDetailScreen(
                        container = container,
                        artistId = entry.arguments?.getLong("artistId") ?: 0L,
                        onBack = { navController.popBackStack() },
                        nav = { navController.navigate(it) },
                    )
                }
                composable(
                    route = Routes.PLAYLIST,
                    arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                ) { entry ->
                    PlaylistDetailScreen(
                        container = container,
                        playlistId = entry.arguments?.getLong("playlistId") ?: 0L,
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            // Bottom stack: mini player above the floating tab bar.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = queue.isNotEmpty() && !nowPlayingExpanded,
                    enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180)),
                ) {
                    MiniPlayer(
                        connection = connection,
                        isDark = dark,
                        hazeState = hazeState,
                        onExpand = { nowPlayingExpanded = true },
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = !nowPlayingExpanded,
                    enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180)),
                ) {
                    GlassTabBar(
                        state = hazeState,
                        isDark = dark,
                        selected = selectedTab,
                        onSelect = { index ->
                            when (index) {
                                0 -> navController.navigateSingleTop(Routes.HOME)
                                1 -> navController.navigateSingleTop(Routes.LIBRARY)
                                2 -> navController.navigateSingleTop(Routes.SEARCH)
                                else -> navController.navigateSingleTop(Routes.SETTINGS)
                            }
                        },
                    )
                }
            }

            // Now Playing sheet sliding up over everything.
            androidx.compose.animation.AnimatedVisibility(
                visible = nowPlayingExpanded,
                enter = slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(300, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160)),
            ) {
                NowPlayingScreen(
                    container = container,
                    isDark = true,
                    onDismiss = { nowPlayingExpanded = false },
                )
            }
        }
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
