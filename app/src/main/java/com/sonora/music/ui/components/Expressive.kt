package com.sonora.music.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A filled shape that slowly spins. Draw content on top of it in a parent Box (content must not rotate). */
@Composable
fun RotatingShape(
    shape: Shape,
    color: Color,
    modifier: Modifier = Modifier,
    durationMillis: Int = 30000,
    clockwise: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (clockwise) 360f else -360f,
        animationSpec = infiniteRepeatable(tween(durationMillis, easing = LinearEasing)),
        label = "angle",
    )
    Box(
        modifier
            .graphicsLayer {
                rotationZ = angle
                this.shape = shape
                clip = true
            }
            .background(color),
    )
}

/** Bouncing equalizer bars: the app's "alive" signature. */
@Composable
fun EqualizerBars(color: Color, modifier: Modifier = Modifier, barCount: Int = 5) {
    val transition = rememberInfiniteTransition(label = "eq")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        repeat(barCount) { index ->
            val fraction by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(480 + index * 140, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 90),
                ),
                label = "bar$index",
            )
            Box(
                Modifier
                    .width(9.dp)
                    .fillMaxHeight(fraction)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
fun ShapeAvatar(
    text: String,
    shape: Shape,
    container: Color,
    content: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.take(1).uppercase(),
            color = content,
            fontSize = (size.value * 0.42f).sp,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

/** Colorful tile with a big decorative shape poking out of the corner. */
@Composable
fun ShapeTile(
    label: String,
    shape: Shape,
    container: Color,
    accent: Color,
    onContainer: Color,
    modifier: Modifier = Modifier,
    height: Dp = 112.dp,
) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(28.dp))
            .background(container),
    ) {
        Box(
            Modifier
                .size(height * 0.9f)
                .align(Alignment.BottomEnd)
                .offset(x = height * 0.22f, y = height * 0.22f)
                .clip(shape)
                .background(accent),
        )
        Text(
            text = label,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
            color = onContainer,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
fun SkeletonBar(modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(10.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}
