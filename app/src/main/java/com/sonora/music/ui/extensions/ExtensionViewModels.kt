package com.sonora.music.ui.extensions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.ExtensionRepository
import com.sonora.music.data.LoadedExtension
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Activity-scoped: every screen reads the same list of loaded extensions. */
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
