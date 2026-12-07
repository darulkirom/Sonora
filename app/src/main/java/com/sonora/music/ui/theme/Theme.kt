package com.sonora.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sonora.music.data.AppSettings
import com.sonora.music.data.ProgressStyle
import com.sonora.music.data.ThemeMode

/** Progress style chosen in Settings; read by every progress indicator in the app. */
val LocalProgressStyle = compositionLocalOf { ProgressStyle.WAVY }

@Composable
fun AppSettings.isDark(): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

// Brand palette used when dynamic color is switched off: violet + teal + raspberry.
private val BrandLight = lightColorScheme(
    primary = Color(0xFF5B3FD6),
    primaryContainer = Color(0xFFE5DEFF),
    onPrimaryContainer = Color(0xFF1B0063),
    secondary = Color(0xFF00696B),
    secondaryContainer = Color(0xFFBDF2F2),
    onSecondaryContainer = Color(0xFF002021),
    tertiary = Color(0xFFB5326B),
    tertiaryContainer = Color(0xFFFFD9E4),
    onTertiaryContainer = Color(0xFF3E001D),
)

private val BrandDark = darkColorScheme(
    primary = Color(0xFFC9BEFF),
    onPrimary = Color(0xFF2E0F9A),
    primaryContainer = Color(0xFF4424BD),
    onPrimaryContainer = Color(0xFFE5DEFF),
    secondary = Color(0xFF9FD6D6),
    secondaryContainer = Color(0xFF004F51),
    onSecondaryContainer = Color(0xFFBDF2F2),
    tertiary = Color(0xFFFFB0CB),
    tertiaryContainer = Color(0xFF8E1752),
    onTertiaryContainer = Color(0xFFFFD9E4),
)

private val SonoraShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonoraTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = settings.isDark()
    val context = LocalContext.current

    val base = when {
        settings.dynamicColor && dark -> dynamicDarkColorScheme(context)
        settings.dynamicColor -> dynamicLightColorScheme(context)
        dark -> BrandDark
        else -> BrandLight
    }
    val scheme = if (dark && settings.amoled) base.toAmoled() else base

    CompositionLocalProvider(LocalProgressStyle provides settings.progressStyle) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = SonoraShapes,
            typography = SonoraTypography,
            content = content,
        )
    }
}

private fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF222222),
)
