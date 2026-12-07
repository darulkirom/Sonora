package com.sonora.music.ui.extensions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.extension.api.Setting
import com.sonora.extension.api.SettingsStore
import com.sonora.music.R
import com.sonora.music.data.LoadedExtension
import com.sonora.music.ui.Screen
import com.sonora.music.ui.components.CtaSize
import com.sonora.music.ui.components.ShapeAvatar
import com.sonora.music.ui.components.SonoraButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExtensionDetailScreen(
    extension: LoadedExtension?,
    onBack: () -> Unit,
    onLogin: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    Screen(
        title = extension?.extension?.metadata?.name ?: stringResource(R.string.ext_not_found),
        onBack = onBack,
    ) { padding ->
        if (extension == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ext_not_found))
            }
            return@Screen
        }

        val meta = extension.extension.metadata
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                ShapeAvatar(
                    text = meta.name,
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    container = scheme.primaryContainer,
                    content = scheme.onPrimaryContainer,
                    size = 88.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(meta.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = stringResource(R.string.ext_version, extension.versionName, extension.packageName),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = meta.description,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant,
            )

            extension.extension.webLogin?.let { login ->
                AccountCard(store = extension.store, cookieKey = login.targetSettingKey, onLogin = onLogin)
            }

            extension.extension.settings.forEach { setting ->
                SettingItem(setting, extension.store)
            }
        }
    }
}

/** The login button adapts: Large while signed out (the screen's main action), Small tonal once signed in. */
@Composable
private fun AccountCard(store: SettingsStore, cookieKey: String, onLogin: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val cookie by store.observeString(cookieKey).collectAsStateWithLifecycle(initialValue = null)
    val loggedIn = !cookie.isNullOrBlank()

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (loggedIn) scheme.tertiaryContainer else scheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (loggedIn) scheme.tertiary else scheme.outline),
                )
                Text(
                    text = stringResource(if (loggedIn) R.string.ext_logged_in else R.string.ext_logged_out),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (loggedIn) {
                SonoraButton(
                    text = stringResource(R.string.ext_relogin),
                    onClick = onLogin,
                    size = CtaSize.Small,
                    tonal = true,
                )
            } else {
                SonoraButton(
                    text = stringResource(R.string.ext_login_webview),
                    onClick = onLogin,
                    size = CtaSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = stringResource(R.string.ext_login_hint),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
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
        shape = MaterialTheme.shapes.large,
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
