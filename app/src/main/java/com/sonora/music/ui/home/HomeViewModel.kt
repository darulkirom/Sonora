package com.sonora.music.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.extension.api.FeedSection
import com.sonora.music.data.ExtensionRepository
import com.sonora.music.data.LoadedExtension
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface HomeState {
    data object NoSource : HomeState
    data object Loading : HomeState
    data class Ready(val sections: List<FeedSection>) : HomeState

    /** [outdated]: the installed extension predates the feed API. [detail] blank means an empty feed. */
    data class Failed(val outdated: Boolean, val detail: String) : HomeState
}

/** Activity-scoped so the feed survives switching tabs. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ExtensionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<HomeState>(HomeState.Loading)
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private var job: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureLoaded()
            repository.extensions.collect { load(it, keepContent = false) }
        }
    }

    /** Pull to refresh: keeps the current shelves on screen while loading. */
    fun reload() = load(repository.extensions.value, keepContent = true)

    /** Retry button: shows the loading state again. */
    fun retry() = load(repository.extensions.value, keepContent = false)

    /** Coming back to Home (e.g. after signing in) retries a failed feed. */
    fun onEnter() {
        if (_state.value is HomeState.Failed) retry()
    }

    private fun load(list: List<LoadedExtension>, keepContent: Boolean) {
        job?.cancel()
        val source = list.firstOrNull()
        if (source == null) {
            _state.value = HomeState.NoSource
            _refreshing.value = false
            return
        }
        val showContent = keepContent && _state.value is HomeState.Ready
        if (!showContent) _state.value = HomeState.Loading
        job = viewModelScope.launch {
            _refreshing.value = showContent
            val result = withContext(Dispatchers.IO) { runCatching { source.extension.getHome() } }
            _state.value = result.fold(
                onSuccess = { sections ->
                    if (sections.isEmpty()) HomeState.Failed(outdated = false, detail = "") else HomeState.Ready(sections)
                },
                onFailure = { error ->
                    val outdated = error is AbstractMethodError || error is NoSuchMethodError
                    HomeState.Failed(outdated, error.message ?: error.javaClass.simpleName)
                },
            )
            _refreshing.value = false
        }
    }
}
