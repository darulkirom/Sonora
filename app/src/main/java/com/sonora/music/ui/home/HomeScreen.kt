package com.sonora.music.ui.home

import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.R
import com.sonora.music.ui.components.EqualizerBars
import com.sonora.music.ui.components.RotatingShape
import com.sonora.music.ui.components.SectionTitle
import com.sonora.music.ui.components.ShapeAvatar
import com.sonora.music.ui.components.SkeletonBar
import com.sonora.music.ui.extensions.ExtensionsViewModel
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
    onManageExtensions: () -> Unit,
    viewModel: ExtensionsViewModel = hiltViewModel(),
) {
    val extensions by viewModel.extensions.collectAsStateWithLifecycle()
    val greeting = remember { greetingRes() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(30.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(greeting), style = MaterialTheme.typography.displaySmall)
                Text(
                    text = stringResource(R.string.home_prompt),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { HeroCard(count = extensions.size, onAction = onManageExtensions) }
        item { SourcesSection(names = extensions.map { it.extension.metadata.name }) }
        item { SoonSection() }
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
            .height(240.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(scheme.primaryContainer),
    ) {
        RotatingShape(
            shape = MaterialShapes.Cookie12Sided.toShape(),
            color = scheme.tertiaryContainer,
            modifier = Modifier
                .size(290.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 110.dp),
        )
        RotatingShape(
            shape = MaterialShapes.Sunny.toShape(),
            color = scheme.secondaryContainer,
            clockwise = false,
            durationMillis = 18000,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 150.dp)
                .size(80.dp),
        )
        EqualizerBars(
            color = scheme.onTertiaryContainer,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 50.dp)
                .size(72.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.6f)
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
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.onPrimaryContainer,
                    contentColor = scheme.primaryContainer,
                ),
            ) {
                Text(stringResource(R.string.home_empty_action))
            }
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

/** Placeholder shelves that pulse until the extension feed exists (phase 2). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SoonSection() {
    val scheme = MaterialTheme.colorScheme
    val labels = listOf(R.string.soon_quick, R.string.soon_daily, R.string.soon_new, R.string.soon_chill)
    val shapes = listOf(
        MaterialShapes.Cookie9Sided.toShape(),
        MaterialShapes.Flower.toShape(),
        MaterialShapes.Clover4Leaf.toShape(),
        MaterialShapes.SoftBurst.toShape(),
    )
    val colors = listOf(
        scheme.primaryContainer,
        scheme.secondaryContainer,
        scheme.tertiaryContainer,
        scheme.surfaceContainerHighest,
    )
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(stringResource(R.string.home_soon))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(labels) { index, label ->
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .graphicsLayer { alpha = pulse },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(148.dp)
                            .clip(shapes[index])
                            .background(colors[index]),
                    )
                    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
                    SkeletonBar(Modifier.fillMaxWidth(0.6f))
                }
            }
        }
    }
}
