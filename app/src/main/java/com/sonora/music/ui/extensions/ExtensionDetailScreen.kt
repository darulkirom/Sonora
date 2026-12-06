package com.sonora.music.ui.extensions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.extension.api.Setting
import com.sonora.extension.api.SettingsStore
import com.sonora.music.R
import com.sonora.music.ui.Screen
import kotlinx.coroutines.launch

@Composable
fun ExtensionDetailScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    viewModel: ExtensionDetailViewModel = hiltViewModel(),
) {
    val loaded by viewModel.extension.collectAsStateWithLifecycle()
    val current = loaded

    Screen(
        title = current?.extension?.metadata?.name ?: stringResource(R.string.ext_not_found),
        onBack = onBack,
    ) { padding ->
        if (current == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ext_not_found))
            }
            return@Screen
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.ext_version, current.versionName, current.packageName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(current.extension.metadata.description, style = MaterialTheme.typography.bodyMedium)

            if (current.extension.webLogin != null) {
                Text(
                    text = stringResource(R.string.ext_account),
                    style = MaterialTheme.typography.titleMedium,
                )
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ext_login_webview))
                }
                Text(
                    text = stringResource(R.string.ext_login_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            current.extension.settings.forEach { setting ->
                SettingItem(setting, current.store)
            }
        }
    }
}

@Composable
private fun SettingItem(setting: Setting, store: SettingsStore) {
    when (setting) {
        is Setting.Text -> TextSetting(setting, store)
        is Setting.Switch -> SwitchSetting(setting, store)
        is Setting.Choice -> ChoiceSetting(setting, store)
    }
}

/**
 * Editable text field backed by the extension's settings store. Every keystroke is persisted, and
 * nothing ever clears the value automatically (this is where the login cookie lives).
 */
@Composable
private fun TextSetting(setting: Setting.Text, store: SettingsStore) {
    val scope = rememberCoroutineScope()
    var text by remember(setting.key) { mutableStateOf("") }
    var loaded by remember(setting.key) { mutableStateOf(false) }

    LaunchedEffect(setting.key) {
        text = store.getString(setting.key) ?: setting.default
        loaded = true
    }

    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = value
            if (loaded) scope.launch { store.putString(setting.key, value) }
        },
        enabled = loaded,
        label = { Text(setting.title) },
        supportingText = setting.summary?.let { summary -> { Text(summary) } },
        singleLine = !setting.multiline,
        minLines = if (setting.multiline) 3 else 1,
        maxLines = if (setting.multiline) 8 else 1,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SwitchSetting(setting: Setting.Switch, store: SettingsStore) {
    val scope = rememberCoroutineScope()
    var checked by remember(setting.key) { mutableStateOf(setting.default) }

    LaunchedEffect(setting.key) {
        checked = store.getBoolean(setting.key) ?: setting.default
    }

    val onChange: (Boolean) -> Unit = { value ->
        checked = value
        scope.launch { store.putBoolean(setting.key, value) }
    }
    ListItem(
        headlineContent = { Text(setting.title) },
        supportingContent = setting.summary?.let { summary -> { Text(summary) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
private fun ChoiceSetting(setting: Setting.Choice, store: SettingsStore) {
    val scope = rememberCoroutineScope()
    var selected by remember(setting.key) { mutableStateOf(setting.default) }

    LaunchedEffect(setting.key) {
        selected = store.getString(setting.key) ?: setting.default
    }

    Column {
        Text(setting.title, style = MaterialTheme.typography.titleSmall)
        setting.options.forEach { (value, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected == value,
                        role = Role.RadioButton,
                        onClick = {
                            selected = value
                            scope.launch { store.putString(setting.key, value) }
                        },
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == value, onClick = null)
                Spacer(Modifier.width(12.dp))
                Text(label)
            }
        }
    }
}
