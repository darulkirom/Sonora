package com.sonora.music.ui.home

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sonora.extension.api.FeedSection
import com.sonora.extension.api.MediaItem
import com.sonora.extension.api.MediaKind
import com.sonora.music.R
import com.sonora.music.data.LoadedExtension
import com.sonora.music.ui.Screen
import com.sonora.music.ui.components.CtaSize
import com.sonora.music.ui.components.EqualizerBars
import com.sonora.music.ui.components.RemoteImage
import com.sonora.music.ui.components.RotatingShape
import com.sonora.music.ui.components.SectionTitle
import com.sonora.music.ui.components.ShapeAvatar
import com.sonora.music.ui.components.SonoraButton
import com.sonora.music.ui.update.UpdateCard
import com.sonora.music.ui.update.UpdateViewModel
import com.sonora.music.ui.update.needsAttention
import java.util.Calendar

@StringRes
private fun greetingRes(): Int = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> R.string.greet_morning
    in 11..14 -> R.string.greet_afternoon
    in 15..17 -> R.string.greet_evening
    else -> R.string.greet_night
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    extensions: List<LoadedExtension>,
    onManageExtensions: () -> Unit,
) {
    // Activity-scoped view models: the feed and the update state survive tab switches.
    val activity = LocalActivity.current as ComponentActivity
    val homeViewModel = viewModel<HomeViewModel>(viewModelStoreOwner = activity)
    val updateViewModel = viewModel<UpdateViewModel>(viewModelStoreOwner = activity)

    val state by homeViewModel.state.collectAsStateWithLifecycle()
    val refreshing by homeViewModel.refreshing.collectAsStateWithLifecycle()
    val update by updateViewModel.state.collectAsStateWithLifecycle()
    val greeting = remember { greetingRes() }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) { homeViewModel.onEnter() }

    Screen(
        title = stringResource(R.string.app_name),
        subtitle = stringResource(greeting),
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = homeViewModel::reload,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Bottom padding leaves room for the floating action button.
                contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                if (update.needsAttention()) {
                    item {
                        UpdateCard(
                            state = update,
                            currentVersion = updateViewModel.currentVersion,
                            onCheck = { updateViewModel.checkForUpdate() },
                            onInstall = updateViewModel::startUpdate,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
                when (val s = state) {
                    HomeState.NoSource -> {
                        item { HeroCard(count = 0, onAction = onManageExtensions, modifier = Modifier.padding(horizontal = 20.dp)) }
                        item { SourcesSection(names = extensions.map { it.extension.metadata.name }, modifier = Modifier.padding(horizontal = 20.dp)) }
                    }
                    HomeState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is HomeState.Failed -> item {
                        FeedError(
                            state = s,
                            onRetry = homeViewModel::retry,
                            onManage = onManageExtensions,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                    is HomeState.Ready -> items(s.sections) { section ->
                        FeedSectionRow(section = section) { item ->
                            item.webUrl?.let { runCatching { uriHandler.openUri(it) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedSectionRow(section: FeedSection, onOpen: (MediaItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(
            text = section.title.ifBlank { stringResource(R.string.home_for_you) },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(section.items) { item -> MediaCard(item = item, onClick = { onOpen(item) }) }
        }
    }
}

@Composable
private fun MediaCard(item: MediaItem, onClick: () -> Unit) {
    val artShape = if (item.kind == MediaKind.ARTIST) CircleShape else RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .width(148.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RemoteImage(
            url = item.thumbnailUrl,
            contentDescription = item.title,
            modifier = Modifier
                .size(148.dp)
                .clip(artShape),
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun FeedError(
    state: HomeState.Failed,
    onRetry: () -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val message = when {
        state.outdated -> stringResource(R.string.home_error_outdated)
        state.detail.isBlank() -> stringResource(R.string.home_error_empty)
        else -> stringResource(R.string.home_error_body, state.detail)
    }
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = scheme.errorContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.home_error_title),
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onErrorContainer,
            )
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = scheme.onErrorContainer)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRetry) { Text(stringResource(R.string.home_retry)) }
                TextButton(onClick = onManage) { Text(stringResource(R.string.home_empty_action)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroCard(count: Int, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val ready = count > 0

    Box(
        modifier
            .fillMaxWidth()
            .height(268.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(scheme.primaryContainer),
    ) {
        RotatingShape(
            shape = MaterialShapes.Cookie12Sided.toShape(),
            color = scheme.tertiaryContainer,
            modifier = Modifier
                .size(290.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 120.dp),
        )
        RotatingShape(
            shape = MaterialShapes.Sunny.toShape(),
            color = scheme.secondaryContainer,
            clockwise = false,
            durationMillis = 18000,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 140.dp)
                .size(76.dp),
        )
        EqualizerBars(
            color = scheme.onTertiaryContainer,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 44.dp)
                .size(72.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.62f)
                .padding(start = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(if (ready) R.string.home_hero_title_ready else R.string.home_hero_title_empty),
                style = MaterialTheme.typography.headlineMedium,
                color = scheme.onPrimaryContainer,
            )
            Text(
                text = if (ready) {
                    stringResource(R.string.home_hero_body_ready, count)
                } else {
                    stringResource(R.string.home_hero_body_empty)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onPrimaryContainer,
            )
            SonoraButton(
                text = stringResource(R.string.home_empty_action),
                onClick = onAction,
                size = CtaSize.Medium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SourcesSection(names: List<String>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(stringResource(R.string.home_sources))
        if (names.isEmpty()) {
            Surface(shape = RoundedCornerShape(24.dp), color = scheme.surfaceContainerHigh) {
                Text(
                    text = stringResource(R.string.home_sources_empty),
                    modifier = Modifier.padding(20.dp),
                    color = scheme.onSurfaceVariant,
                )
            }
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                names.forEach { name ->
                    Surface(shape = CircleShape, color = scheme.secondaryContainer) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ShapeAvatar(
                                text = name,
                                shape = MaterialShapes.Cookie6Sided.toShape(),
                                container = scheme.secondary,
                                content = scheme.onSecondary,
                                size = 38.dp,
                            )
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}
