package com.sonora.music.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sonora.music.R
import com.sonora.music.ui.extensions.ExtensionDetailScreen
import com.sonora.music.ui.extensions.ExtensionLoginScreen
import com.sonora.music.ui.extensions.ExtensionsScreen
import com.sonora.music.ui.home.HomeScreen
import com.sonora.music.ui.home.LibraryScreen
import com.sonora.music.ui.home.SearchScreen
import com.sonora.music.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val EXTENSIONS = "extensions"
    const val EXTENSION_DETAIL = "extension/{id}"
    const val EXTENSION_LOGIN = "login/{id}"

    fun detail(id: String) = "extension/${Uri.encode(id)}"
    fun login(id: String) = "login/${Uri.encode(id)}"
}

private enum class TopLevel(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
) {
    HomeTab(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    SearchTab(Routes.SEARCH, R.string.nav_search, Icons.Filled.Search),
    LibraryTab(Routes.LIBRARY, R.string.nav_library, Icons.Filled.Favorite),
    SettingsTab(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonoraApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBar = TopLevel.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBar) {
                ShortNavigationBar {
                    TopLevel.entries.forEach { item ->
                        ShortNavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(stringResource(item.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            enterTransition = {
                fadeIn(tween(240, delayMillis = 60)) +
                    scaleIn(
                        initialScale = 0.93f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    )
            },
            exitTransition = { fadeOut(tween(90)) },
            popEnterTransition = {
                fadeIn(tween(240, delayMillis = 60)) +
                    scaleIn(
                        initialScale = 0.93f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    )
            },
            popExitTransition = { fadeOut(tween(90)) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(onManageExtensions = { navController.navigate(Routes.EXTENSIONS) })
            }
            composable(Routes.SEARCH) { SearchScreen() }
            composable(Routes.LIBRARY) { LibraryScreen() }
            composable(Routes.SETTINGS) {
                SettingsScreen(onOpenExtensions = { navController.navigate(Routes.EXTENSIONS) })
            }
            composable(Routes.EXTENSIONS) {
                ExtensionsScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { id -> navController.navigate(Routes.detail(id)) },
                )
            }
            composable(
                route = Routes.EXTENSION_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                ExtensionDetailScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.login(id)) },
                )
            }
            composable(
                route = Routes.EXTENSION_LOGIN,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) {
                ExtensionLoginScreen(
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() },
                )
            }
        }
    }
}
