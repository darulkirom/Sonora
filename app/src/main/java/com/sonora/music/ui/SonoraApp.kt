package com.sonora.music.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AppBarRow
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.sonora.music.R
import com.sonora.music.ui.components.ShuffleIcon
import com.sonora.music.ui.extensions.ExtensionDetailScreen
import com.sonora.music.ui.extensions.ExtensionLoginScreen
import com.sonora.music.ui.extensions.ExtensionsScreen
import com.sonora.music.ui.extensions.ExtensionsViewModel
import com.sonora.music.ui.home.HomeScreen
import com.sonora.music.ui.home.LibraryScreen
import com.sonora.music.ui.home.SearchScreen
import com.sonora.music.ui.settings.SettingsScreen
import com.sonora.music.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

// Navigation 3 keys: plain serializable values that live on the back stack.
@Serializable data object HomeKey : NavKey
@Serializable data object SearchKey : NavKey
@Serializable data object LibraryKey : NavKey
@Serializable data object SettingsKey : NavKey
@Serializable data object ExtensionsKey : NavKey
@Serializable data class ExtensionDetailKey(val id: String) : NavKey
@Serializable data class ExtensionLoginKey(val id: String) : NavKey

private enum class TopLevel(
    val key: NavKey,
    @StringRes val label: Int,
    val icon: ImageVector,
) {
    Home(HomeKey, R.string.nav_home, Icons.Filled.Home),
    Search(SearchKey, R.string.nav_search, Icons.Filled.Search),
    Library(LibraryKey, R.string.nav_library, Icons.Filled.Favorite),
    Settings(SettingsKey, R.string.nav_settings, Icons.Filled.Settings),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonoraApp(
    settingsViewModel: SettingsViewModel,
    extensionsViewModel: ExtensionsViewModel,
) {
    val backStack = rememberNavBackStack(HomeKey)
    val current = backStack.lastOrNull()
    val showBar = TopLevel.entries.any { it.key == current }

    val extensions by extensionsViewModel.extensions.collectAsStateWithLifecycle()
    val errors by extensionsViewModel.errors.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val shuffleSoon = stringResource(R.string.fab_shuffle_soon)
    val shuffleLabel = stringResource(R.string.fab_shuffle)
    val labels = TopLevel.entries.map { stringResource(it.label) }

    // Switching tabs keeps Home as the base so back always walks tab -> Home -> exit.
    fun selectTab(tab: TopLevel) {
        if (backStack.lastOrNull() == tab.key) return
        backStack.clear()
        backStack.add(HomeKey)
        if (tab.key != HomeKey) backStack.add(tab.key)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (current == HomeKey) {
                MediumFloatingActionButton(
                    onClick = { scope.launch { snackbar.showSnackbar(shuffleSoon) } },
                ) {
                    Icon(
                        imageVector = ShuffleIcon,
                        contentDescription = shuffleLabel,
                        modifier = Modifier.size(FloatingActionButtonDefaults.MediumIconSize),
                    )
                }
            }
        },
        bottomBar = {
            if (showBar) {
                FlexibleBottomAppBar(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = BottomAppBarDefaults.FlexibleFixedHorizontalArrangement,
                ) {
                    AppBarRow(
                        overflowIndicator = { menuState ->
                            IconButton(
                                onClick = {
                                    if (menuState.isExpanded) menuState.dismiss() else menuState.show()
                                },
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = null)
                            }
                        },
                    ) {
                        TopLevel.entries.forEachIndexed { index, tab ->
                            clickableItem(
                                onClick = { selectTab(tab) },
                                icon = { TabIcon(tab.icon, labels[index], selected = current == tab.key) },
                                label = labels[index],
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<HomeKey> {
                    HomeScreen(
                        extensions = extensions,
                        onManageExtensions = { backStack.add(ExtensionsKey) },
                    )
                }
                entry<SearchKey> { SearchScreen() }
                entry<LibraryKey> { LibraryScreen() }
                entry<SettingsKey> {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onOpenExtensions = { backStack.add(ExtensionsKey) },
                    )
                }
                entry<ExtensionsKey> {
                    ExtensionsScreen(
                        extensions = extensions,
                        errors = errors,
                        onRefresh = extensionsViewModel::refresh,
                        onBack = { backStack.removeLastOrNull() },
                        onOpen = { id -> backStack.add(ExtensionDetailKey(id)) },
                    )
                }
                entry<ExtensionDetailKey> { key ->
                    ExtensionDetailScreen(
                        extension = extensions.firstOrNull { it.id == key.id },
                        onBack = { backStack.removeLastOrNull() },
                        onLogin = { backStack.add(ExtensionLoginKey(key.id)) },
                    )
                }
                entry<ExtensionLoginKey> { key ->
                    ExtensionLoginScreen(
                        extension = extensions.firstOrNull { it.id == key.id },
                        onBack = { backStack.removeLastOrNull() },
                        onDone = { backStack.removeLastOrNull() },
                    )
                }
            },
        )
    }
}

/** Icon of a bottom-bar item; the selected tab gets a tonal circle behind it. */
@Composable
private fun TabIcon(icon: ImageVector, label: String, selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) scheme.secondaryContainer else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        )
    }
}
