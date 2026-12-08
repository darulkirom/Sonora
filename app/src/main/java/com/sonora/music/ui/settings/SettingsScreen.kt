package com.sonora.music.ui.settings

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sonora.music.R
import com.sonora.music.data.ProgressStyle
import com.sonora.music.data.ThemeMode
import com.sonora.music.ui.Screen
import com.sonora.music.ui.components.ChoiceChips
import com.sonora.music.ui.components.ShapeAvatar
import com.sonora.music.ui.components.StyledCircularProgress
import com.sonora.music.ui.components.StyledLinearProgress
import com.sonora.music.ui.update.UpdateCard
import com.sonora.music.ui.update.UpdateViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenExtensions: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var language by remember { mutableStateOf(currentLanguage()) }

    // Same activity-scoped instance the Home banner uses.
    val activity = LocalActivity.current as ComponentActivity
    val updateViewModel = viewModel<UpdateViewModel>(viewModelStoreOwner = activity)
    val update by updateViewModel.state.collectAsStateWithLifecycle()

    Screen(
        title = stringResource(R.string.nav_settings),
        subtitle = stringResource(R.string.settings_subtitle),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsCard(R.string.settings_appearance) {
                ChoiceChips(
                    options = listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark,
                    ),
                    selected = settings.themeMode,
                    onSelect = viewModel::setThemeMode,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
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

            SettingsCard(R.string.settings_progress) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ProgressStyle.entries.forEach { style ->
                        ProgressStyleCard(
                            style = style,
                            selected = settings.progressStyle == style,
                            onClick = { viewModel.setProgressStyle(style) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_progress_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            SettingsCard(R.string.settings_language) {
                ChoiceChips(
                    options = listOf(
                        "system" to R.string.language_system,
                        "en" to R.string.language_en,
                        "id" to R.string.language_id,
                    ),
                    selected = language,
                    onSelect = { tag ->
                        language = tag
                        setLanguage(tag)
                    },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            ExtensionsEntry(onOpenExtensions)

            UpdateCard(
                state = update,
                currentVersion = updateViewModel.currentVersion,
                onCheck = { updateViewModel.checkForUpdate() },
                onInstall = updateViewModel::startUpdate,
            )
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

/** Live preview of a progress style: tap to pick it, the whole app follows. */
@Composable
private fun ProgressStyleCard(
    style: ProgressStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val progress by rememberInfiniteTransition(label = "preview").animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "progress",
    )
    val label = when (style) {
        ProgressStyle.WAVY -> R.string.progress_wavy
        ProgressStyle.FLAT -> R.string.progress_flat
    }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerHigh,
        border = if (selected) BorderStroke(3.dp, scheme.primary) else BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StyledLinearProgress(style, progress, Modifier.fillMaxWidth())
            StyledCircularProgress(style, progress, Modifier.size(52.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                }
                Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            }
        }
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
