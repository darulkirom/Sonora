package com.sonora.music.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.update.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val repository: UpdateRepository,
) : ViewModel() {

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data object UpToDate : State
        data class Available(val release: UpdateRepository.Release) : State
        data class Downloading(val release: UpdateRepository.Release, val progress: Float) : State

        /** Downloaded, but Android wants the user to allow installs from Sonora first. */
        data class NeedsPermission(val release: UpdateRepository.Release, val file: File) : State
        data class Failed(val message: String) : State
    }

    val currentVersion: String = repository.currentVersionName

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    fun check() {
        val current = _state.value
        if (current is State.Checking || current is State.Downloading) return
        viewModelScope.launch {
            _state.value = State.Checking
            _state.value = runCatching { repository.fetchLatest() }.fold(
                onSuccess = { release ->
                    if (release != null && release.number > repository.currentVersionCode) {
                        State.Available(release)
                    } else {
                        State.UpToDate
                    }
                },
                onFailure = { State.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }
    }

    fun downloadAndInstall() {
        val release = when (val current = _state.value) {
            is State.Available -> current.release
            is State.NeedsPermission -> {
                // Permission screen was shown; try the install again with the file we already have.
                if (repository.install(current.file)) _state.value = State.Idle
                return
            }
            else -> return
        }
        viewModelScope.launch {
            _state.value = State.Downloading(release, 0f)
            runCatching {
                repository.download(release) { progress ->
                    _state.value = State.Downloading(release, progress)
                }
            }.onSuccess { file ->
                _state.value = if (repository.install(file)) State.Idle else State.NeedsPermission(release, file)
            }.onFailure {
                _state.value = State.Failed(it.message ?: it.javaClass.simpleName)
            }
        }
    }
}
