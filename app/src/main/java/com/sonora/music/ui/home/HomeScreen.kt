package com.sonora.music.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sonora.music.R
import com.sonora.music.data.LoadedExtension
import com.sonora.music.ui.Screen
import com.sonora.music.ui.components.CtaSize
import com.sonora.music.ui.components.EqualizerBars
import com.sonora.music.ui.components.RotatingShape
import com.sonora.music.ui.components.SectionTitle
import com.sonora.music.ui.components.ShapeAvatar
import com.sonora.music.ui.components.SonoraButton
import java.util.Calendar

@StringRes
private fun greetingRes(): Int = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> R.string.greet_morning
    in 11..14 -> R.string.greet_afternoon
    in 15..17 -> R.string.greet_evening
    else -> R.string.greet_night
}

@Composable
fun HomeScreen(
    extensions: List<LoadedExtension>,
    onManageExtensions: () -> Unit,
) {
    val greeting = remember { greetingRes() }

    Screen(
        title = stringResource(R.string.app_name),
        subtitle = stringResource(greeting),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            // Bottom padding leaves room for the floating action button.
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            item { HeroCard(count = extensions.size, onAction = onManageExtensions) }
            item { SourcesSection(names = extensions.map { it.extension.metadata.name }) }
            item { DiscoverSection() }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroCard(count: Int, onAction: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ready = count > 0

    Box(
        Modifier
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
private fun SourcesSection(names: List<String>) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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

private class DiscoverTile(
    @StringRes val label: Int,
    val shape: Shape,
    val container: Color,
    val accent: Color,
    val onContainer: Color,
)

/** Placeholder shelf in a multi-browse carousel until the extension feed exists (phase 2). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DiscoverSection() {
    val scheme = MaterialTheme.colorScheme
    val tiles = listOf(
        DiscoverTile(R.string.soon_quick, MaterialShapes.Cookie9Sided.toShape(), scheme.primaryContainer, scheme.primary.copy(alpha = 0.35f), scheme.onPrimaryContainer),
        DiscoverTile(R.string.soon_daily, MaterialShapes.Flower.toShape(), scheme.secondaryContainer, scheme.secondary.copy(alpha = 0.35f), scheme.onSecondaryContainer),
        DiscoverTile(R.string.soon_new, MaterialShapes.Clover4Leaf.toShape(), scheme.tertiaryContainer, scheme.tertiary.copy(alpha = 0.35f), scheme.onTertiaryContainer),
        DiscoverTile(R.string.soon_chill, MaterialShapes.SoftBurst.toShape(), scheme.surfaceContainerHighest, scheme.outline.copy(alpha = 0.35f), scheme.onSurface),
        DiscoverTile(R.string.soon_discover, MaterialShapes.Sunny.toShape(), scheme.primaryContainer, scheme.primary.copy(alpha = 0.35f), scheme.onPrimaryContainer),
        DiscoverTile(R.string.soon_artists, MaterialShapes.Gem.toShape(), scheme.secondaryContainer, scheme.secondary.copy(alpha = 0.35f), scheme.onSecondaryContainer),
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(stringResource(R.string.home_soon))
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { tiles.size },
            modifier = Modifier.fillMaxWidth(),
            preferredItemWidth = 180.dp,
            itemSpacing = 8.dp,
        ) { index ->
            val tile = tiles[index]
            Box(
                Modifier
                    .height(216.dp)
                    .maskClip(MaterialTheme.shapes.extraLarge)
                    .background(tile.container),
            ) {
                Box(
                    Modifier
                        .size(150.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 40.dp, y = 40.dp)
                        .clip(tile.shape)
                        .background(tile.accent),
                )
                Text(
                    text = stringResource(tile.label),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(18.dp),
                    color = tile.onContainer,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                )
            }
        }
    }
}
