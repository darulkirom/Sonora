package com.sonora.music.ui.extensions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.ExtensionRepository
import com.sonora.music.data.LoadedExtension
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExtensionsViewModel @Inject constructor(
    private val repository: ExtensionRepository,
) : ViewModel() {

    val extensions: StateFlow<List<LoadedExtension>> = repository.extensions
    val errors: StateFlow<List<String>> = repository.errors

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }
}

/** Used by both the extension detail screen and the login screen (nav argument: id). */
@HiltViewModel
class ExtensionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ExtensionRepository,
) : ViewModel() {

    private val id: String = checkNotNull(savedStateHandle.get<String>("id"))

    val extension: StateFlow<LoadedExtension?> = repository.extensions
        .map { list -> list.firstOrNull { it.id == id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch { repository.ensureLoaded() }
    }
}
