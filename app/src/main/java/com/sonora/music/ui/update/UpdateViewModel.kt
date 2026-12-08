package com.sonora.music.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.ExtensionRepository
import com.sonora.music.data.InstallEvents
import com.sonora.music.data.InstallResult
import com.sonora.music.data.UpdateInfo
import com.sonora.music.data.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

enum class FailKind { NETWORK, PERMISSION, INSTALL }

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Downloading(val fileName: String, val progress: Float) : UpdateUiState
    data class Installing(val step: Int, val total: Int) : UpdateUiState
    data class Failed(val kind: FailKind, val detail: String?) : UpdateUiState
}

/** The Home banner shows only states that need attention. */
fun UpdateUiState.needsAttention(): Boolean = this is UpdateUiState.Available ||
    this is UpdateUiState.Downloading ||
    this is UpdateUiState.Installing ||
    this is UpdateUiState.Failed

/** Activity-scoped: Home banner and Settings card share one state. */
@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val repository: UpdateRepository,
    private val extensions: ExtensionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    val currentVersion: String get() = repository.currentVersionLabel

    private var lastInfo: UpdateInfo? = null
    private var pending: List<File> = emptyList()
    private var step = 0

    init {
        checkForUpdate(silent = true)
        viewModelScope.launch { InstallEvents.results.collect(::onInstallResult) }
    }

    /** [silent]: automatic check at startup, so errors and "up to date" show nothing. */
    fun checkForUpdate(silent: Boolean = false) {
        val current = _state.value
        if (current is UpdateUiState.Checking || current is UpdateUiState.Downloading || current is UpdateUiState.Installing) return
        if (!silent) _state.value = UpdateUiState.Checking
        viewModelScope.launch {
            runCatching { repository.check() }.fold(
                onSuccess = { info ->
                    if (info.assets.isEmpty()) {
                        lastInfo = null
                        _state.value = if (silent) UpdateUiState.Idle else UpdateUiState.UpToDate
                    } else {
                        lastInfo = info
                        _state.value = UpdateUiState.Available(info)
                    }
                },
                onFailure = { error ->
                    _state.value = if (silent) UpdateUiState.Idle else UpdateUiState.Failed(FailKind.NETWORK, error.message)
                },
            )
        }
    }

    fun startUpdate() {
        val info = lastInfo ?: return
        val current = _state.value
        if (current is UpdateUiState.Downloading || current is UpdateUiState.Installing) return
        if (!repository.canInstall()) {
            repository.openInstallPermissionSettings()
            _state.value = UpdateUiState.Failed(FailKind.PERMISSION, null)
            return
        }
        viewModelScope.launch {
            try {
                val files = mutableListOf<File>()
                for (asset in info.assets) {
                    _state.value = UpdateUiState.Downloading(asset.name, 0f)
                    files += repository.download(asset) { progress ->
                        _state.value = UpdateUiState.Downloading(asset.name, progress)
                    }
                }
                pending = files
                step = 0
                installNext()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                _state.value = UpdateUiState.Failed(FailKind.NETWORK, error.message)
            }
        }
    }

    private fun installNext() {
        if (step >= pending.size) {
            // Only reached when the app itself was not part of the update.
            lastInfo = null
            _state.value = UpdateUiState.UpToDate
            viewModelScope.launch { extensions.refresh() }
            return
        }
        _state.value = UpdateUiState.Installing(step + 1, pending.size)
        try {
            repository.commitInstall(pending[step])
        } catch (error: Throwable) {
            _state.value = UpdateUiState.Failed(FailKind.INSTALL, error.message)
        }
    }

    private fun onInstallResult(result: InstallResult) {
        if (_state.value !is UpdateUiState.Installing) return
        if (result.success) {
            step++
            installNext()
        } else {
            _state.value = UpdateUiState.Failed(FailKind.INSTALL, result.message)
        }
    }
}
