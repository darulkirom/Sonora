package com.sonora.music.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sonora.music.R
import com.sonora.music.ui.components.SectionTitle
import com.sonora.music.ui.components.ShapeTile

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchScreen() {
    val scheme = MaterialTheme.colorScheme
    val moods = listOf(
        R.string.mood_focus to MaterialShapes.Cookie9Sided.toShape(),
        R.string.mood_chill to MaterialShapes.Flower.toShape(),
        R.string.mood_energy to MaterialShapes.Sunny.toShape(),
        R.string.mood_melancholy to MaterialShapes.Clover4Leaf.toShape(),
        R.string.mood_night to MaterialShapes.SoftBurst.toShape(),
        R.string.mood_road to MaterialShapes.Gem.toShape(),
    )
    val palette = listOf(
        Triple(scheme.primaryContainer, scheme.primary, scheme.onPrimaryContainer),
        Triple(scheme.secondaryContainer, scheme.secondary, scheme.onSecondaryContainer),
        Triple(scheme.tertiaryContainer, scheme.tertiary, scheme.onTertiaryContainer),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item { Text(stringResource(R.string.search_title), style = MaterialTheme.typography.displayMedium) }
        item {
            Surface(
                shape = CircleShape,
                color = scheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
                    Spacer12()
                    Text(
                        text = stringResource(R.string.search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { SectionTitle(stringResource(R.string.search_moods)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                moods.chunked(2).forEachIndexed { rowIndex, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEachIndexed { colIndex, (label, shape) ->
                            val (container, accent, onContainer) = palette[(rowIndex + colIndex) % palette.size]
                            ShapeTile(
                                label = stringResource(label),
                                shape = shape,
                                container = container,
                                accent = accent.copy(alpha = 0.35f),
                                onContainer = onContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.search_soon),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryScreen() {
    val scheme = MaterialTheme.colorScheme
    val tiles: List<Triple<Int, Shape, Triple<Color, Color, Color>>> = listOf(
        Triple(R.string.lib_liked, MaterialShapes.Cookie9Sided.toShape(), Triple(scheme.tertiaryContainer, scheme.tertiary, scheme.onTertiaryContainer)),
        Triple(R.string.lib_playlists, MaterialShapes.Flower.toShape(), Triple(scheme.primaryContainer, scheme.primary, scheme.onPrimaryContainer)),
        Triple(R.string.lib_downloads, MaterialShapes.Clover4Leaf.toShape(), Triple(scheme.secondaryContainer, scheme.secondary, scheme.onSecondaryContainer)),
        Triple(R.string.lib_history, MaterialShapes.SoftBurst.toShape(), Triple(scheme.surfaceContainerHighest, scheme.outline, scheme.onSurface)),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item { Text(stringResource(R.string.library_title), style = MaterialTheme.typography.displayMedium) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tiles.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { (label, shape, colors) ->
                            ShapeTile(
                                label = stringResource(label),
                                shape = shape,
                                container = colors.first,
                                accent = colors.second.copy(alpha = 0.35f),
                                onContainer = colors.third,
                                modifier = Modifier.weight(1f),
                                height = 168.dp,
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.library_soon),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Spacer12() {
    androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp).size(0.dp))
}
