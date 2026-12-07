package com.sonora.music.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sonora.music.data.ProgressStyle
import com.sonora.music.ui.theme.LocalProgressStyle

/** Adaptive CTA sizes from the M3 Expressive button spec: 40dp, 56dp and 96dp tall. */
enum class CtaSize { Small, Medium, Large }

/**
 * One button for every call to action. Size follows importance: Large for the single most
 * important action on a screen, Medium for normal primary actions, Small for secondary ones.
 * Shape is always the fully rounded (pill) variant.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonoraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: CtaSize = CtaSize.Medium,
    tonal: Boolean = false,
    enabled: Boolean = true,
) {
    val height = when (size) {
        CtaSize.Small -> ButtonDefaults.MinHeight
        CtaSize.Medium -> ButtonDefaults.MediumContainerHeight
        CtaSize.Large -> ButtonDefaults.LargeContainerHeight
    }
    val padding = ButtonDefaults.contentPaddingFor(height)
    val textStyle = ButtonDefaults.textStyleFor(height)
    val sized = modifier.heightIn(min = height)

    if (tonal) {
        FilledTonalButton(
            onClick = onClick,
            modifier = sized,
            enabled = enabled,
            shape = CircleShape,
            contentPadding = padding,
        ) {
            Text(text, style = textStyle)
        }
    } else {
        Button(
            onClick = onClick,
            modifier = sized,
            enabled = enabled,
            shape = CircleShape,
            contentPadding = padding,
        ) {
            Text(text, style = textStyle)
        }
    }
}

/** Pill-shaped FilterChips that share the row evenly: used for theme and language pickers. */
@Composable
fun <T> ChoiceChips(
    options: List<Pair<T, Int>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(value) },
                label = {
                    Text(
                        text = stringResource(label),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                shape = CircleShape,
                leadingIcon = if (isSelected) {
                    ({ Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) })
                } else {
                    null
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** [progress] == null means indeterminate. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StyledLinearProgress(style: ProgressStyle, progress: Float?, modifier: Modifier = Modifier) {
    when (style) {
        ProgressStyle.WAVY -> if (progress == null) {
            LinearWavyProgressIndicator(modifier = modifier)
        } else {
            LinearWavyProgressIndicator(progress = { progress }, modifier = modifier)
        }
        ProgressStyle.FLAT -> if (progress == null) {
            LinearProgressIndicator(modifier = modifier)
        } else {
            LinearProgressIndicator(progress = { progress }, modifier = modifier)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StyledCircularProgress(style: ProgressStyle, progress: Float?, modifier: Modifier = Modifier) {
    when (style) {
        ProgressStyle.WAVY -> if (progress == null) {
            CircularWavyProgressIndicator(modifier = modifier)
        } else {
            CircularWavyProgressIndicator(progress = { progress }, modifier = modifier)
        }
        ProgressStyle.FLAT -> if (progress == null) {
            CircularProgressIndicator(modifier = modifier)
        } else {
            CircularProgressIndicator(progress = { progress }, modifier = modifier)
        }
    }
}

/** Indeterminate indicators that follow the style picked in Settings. */
@Composable
fun SonoraCircularProgress(modifier: Modifier = Modifier) =
    StyledCircularProgress(LocalProgressStyle.current, null, modifier)

@Composable
fun SonoraLinearProgress(progress: Float?, modifier: Modifier = Modifier) =
    StyledLinearProgress(LocalProgressStyle.current, progress, modifier)
