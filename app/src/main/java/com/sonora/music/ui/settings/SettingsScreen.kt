package com.sonora.music.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.R
import com.sonora.music.data.ThemeMode
import com.sonora.music.ui.LargeScreen
import com.sonora.music.ui.components.ShapeAvatar

@Composable
fun SettingsScreen(
    onOpenExtensions: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var language by remember { mutableStateOf(currentLanguage()) }
    val languageOptions = listOf(
        "system" to R.string.language_system,
        "en" to R.string.language_en,
        "id" to R.string.language_id,
    )

    LargeScreen(
        title = stringResource(R.string.nav_settings),
        subtitle = stringResource(R.string.settings_subtitle),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsCard(R.string.settings_appearance) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        ThemeTile(
                            mode = mode,
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SwitchRow(
                    title = R.string.settings_dynamic_color,
                    summary = R.string.settings_dynamic_color_summary,
                    checked = settings.dynamicColor,
                    onChange = viewModel::setDynamicColor,
                )
                SwitchRow(
                    title = R.string.settings_amoled,
                    summary = R.string.settings_amoled_summary,
                    checked = settings.amoled,
                    enabled = settings.themeMode != ThemeMode.LIGHT,
                    onChange = viewModel::setAmoled,
                )
            }

            SettingsCard(R.string.settings_language) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    languageOptions.forEach { (tag, label) ->
                        val selected = language == tag
                        FilterChip(
                            selected = selected,
                            onClick = {
                                language = tag
                                setLanguage(tag)
                            },
                            label = { Text(stringResource(label)) },
                            shape = CircleShape,
                            leadingIcon = if (selected) {
                                ({ Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) })
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            ExtensionsEntry(onOpenExtensions)
        }
    }
}

@Composable
private fun SettingsCard(titleRes: Int, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            content()
        }
    }
}

/** Visual theme picker: each tile previews what the theme looks like. */
@Composable
private fun ThemeTile(mode: ThemeMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val label = when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
    val scheme = MaterialTheme.colorScheme
    val tileShape = RoundedCornerShape(22.dp)
    val borderWidth = if (selected) 3.dp else 1.dp
    val borderColor = if (selected) scheme.primary else scheme.outlineVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .border(borderWidth, borderColor, tileShape)
                .padding(borderWidth)
                .clip(RoundedCornerShape(18.dp)),
        ) {
            when (mode) {
                ThemeMode.LIGHT -> ThemePreview(Color(0xFFFAF8FF), Color(0xFF5B3FD6))
                ThemeMode.DARK -> ThemePreview(Color(0xFF0D0D10), Color(0xFFC9BEFF))
                ThemeMode.SYSTEM -> Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { ThemePreview(Color(0xFFFAF8FF), Color(0xFF5B3FD6)) }
                    Box(Modifier.weight(1f).fillMaxHeight()) { ThemePreview(Color(0xFF0D0D10), Color(0xFFC9BEFF)) }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
            }
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ThemePreview(background: Color, accent: Color) {
    Box(Modifier.fillMaxSize().background(background)) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(width = 34.dp, height = 8.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.45f)),
        )
    }
}

@Composable
private fun SwitchRow(
    title: Int,
    summary: Int,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(summary)) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                enabled = enabled,
                thumbContent = if (checked) {
                    ({ Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) })
                } else {
                    null
                },
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(enabled = enabled) { onChange(!checked) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExtensionsEntry(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ShapeAvatar(
                text = "E",
                shape = MaterialShapes.Cookie6Sided.toShape(),
                container = scheme.secondary,
                content = scheme.onSecondary,
                size = 56.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_extensions),
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSecondaryContainer,
                )
                Text(
                    text = stringResource(R.string.settings_extensions_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSecondaryContainer,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSecondaryContainer,
            )
        }
    }
}

private fun currentLanguage(): String {
    val locales = AppCompatDelegate.getApplicationLocales()
    if (locales.isEmpty) return "system"
    return when (locales[0]?.language) {
        "id", "in" -> "id"
        else -> "en"
    }
}

private fun setLanguage(tag: String) {
    val locales = if (tag == "system") {
        LocaleListCompat.getEmptyLocaleList()
    } else {
        LocaleListCompat.forLanguageTags(tag)
    }
    AppCompatDelegate.setApplicationLocales(locales)
}
