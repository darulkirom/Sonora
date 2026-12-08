package com.sonora.music.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sonora.music.R

/** Update status plus the one action that fits it. Used on Home (when attention is needed) and in Settings. */
@Composable
fun UpdateCard(
    state: UpdateUiState,
    currentVersion: String,
    onCheck: () -> Unit,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val highlight = state is UpdateUiState.Available ||
        state is UpdateUiState.Downloading ||
        state is UpdateUiState.Installing
    val busy = state is UpdateUiState.Checking ||
        state is UpdateUiState.Downloading ||
        state is UpdateUiState.Installing
    val contentColor = if (highlight) scheme.onTertiaryContainer else scheme.onSurface

    val status = when (state) {
        UpdateUiState.Idle -> stringResource(R.string.update_current, currentVersion)
        UpdateUiState.Checking -> stringResource(R.string.update_checking)
        UpdateUiState.UpToDate -> stringResource(R.string.update_uptodate, currentVersion)
        is UpdateUiState.Available -> stringResource(R.string.update_available, state.info.build)
        is UpdateUiState.Downloading -> stringResource(R.string.update_downloading, state.fileName)
        is UpdateUiState.Installing -> stringResource(R.string.update_installing, state.step, state.total)
        is UpdateUiState.Failed -> when (state.kind) {
            FailKind.NETWORK -> stringResource(R.string.update_failed_network, state.detail.orEmpty())
            FailKind.PERMISSION -> stringResource(R.string.update_failed_permission)
            FailKind.INSTALL -> stringResource(R.string.update_failed_install, state.detail.orEmpty())
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (highlight) scheme.tertiaryContainer else scheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.update_title),
                style = MaterialTheme.typography.titleMedium,
                color = if (highlight) scheme.onTertiaryContainer else scheme.primary,
            )
            Text(text = status, style = MaterialTheme.typography.bodyMedium, color = contentColor)

            when (state) {
                is UpdateUiState.Downloading ->
                    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                is UpdateUiState.Installing, UpdateUiState.Checking ->
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                else -> Unit
            }

            val canInstall = state is UpdateUiState.Available ||
                (state is UpdateUiState.Failed && state.kind != FailKind.NETWORK)
            if (canInstall) {
                Button(onClick = onInstall) { Text(stringResource(R.string.update_install)) }
            } else {
                OutlinedButton(onClick = onCheck, enabled = !busy) {
                    Text(stringResource(R.string.update_check))
                }
            }
        }
    }
}
