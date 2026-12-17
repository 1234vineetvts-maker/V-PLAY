package com.example.ui.main

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.VPlayDatabase
import com.example.data.local.VideoItemEntity
import com.example.data.preferences.PlayerPreferences
import com.example.data.preferences.PlayerPreferencesRepository
import com.example.data.repository.MediaLibraryRepository
import com.example.data.repository.SampleStreamPreset
import com.example.model.AspectMode
import com.example.model.ThemeMode
import com.example.model.VideoSourceType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("All"),
    LOCAL("Local"),
    STREAMS("Streams"),
    FAVORITES("Favorites")
}

data class LibraryUiState(
    val videos: List<VideoItemEntity> = emptyList(),
    val mostRecentVideo: VideoItemEntity? = null,
    val selectedFilter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = ""
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VPlayDatabase.getInstance(application)
    private val repository = MediaLibraryRepository(application, database.videoDao())
    private val preferencesRepo = PlayerPreferencesRepository(application)

    private val selectedFilter = MutableStateFlow(LibraryFilter.ALL)
    private val searchQuery = MutableStateFlow("")

    val curatedTestStreams: List<SampleStreamPreset> = repository.curatedTestStreams

    val preferences: StateFlow<PlayerPreferences> = preferencesRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PlayerPreferences()
        )

    val libraryUiState: StateFlow<LibraryUiState> = combine(
        repository.allVideos,
        repository.mostRecentPlayed,
        selectedFilter,
        searchQuery
    ) { allVideos, recent, filter, query ->
        val filtered = allVideos.filter { item ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.LOCAL -> item.sourceType == VideoSourceType.LOCAL.name
                LibraryFilter.STREAMS -> item.sourceType == VideoSourceType.STREAM.name
                LibraryFilter.FAVORITES -> item.isFavorite
            }
            val matchesQuery = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.formatLabel.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
        LibraryUiState(
            videos = filtered,
            mostRecentVideo = recent,
            selectedFilter = filter,
            searchQuery = query
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LibraryUiState()
    )

    fun setFilter(filter: LibraryFilter) {
        selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun importLocalVideos(
        uris: List<Uri>,
        takePersistable: Boolean,
        onPlayFirst: ((Long) -> Unit)? = null
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var firstId: Long? = null
            uris.forEach { uri ->
                val saved = repository.importLocalUri(uri, takePersistable)
                if (firstId == null) firstId = saved.id
            }
            firstId?.let { id -> onPlayFirst?.invoke(id) }
        }
    }

    fun openStreamAndPlay(
        url: String,
        title: String?,
        subtitleUrl: String? = null,
        headers: Map<String, String> = emptyMap(),
        onReadyToPlay: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val saved = repository.saveOrUpdateStream(
                url = url,
                title = title,
                subtitleUrl = subtitleUrl,
                headers = headers
            )
            onReadyToPlay(saved.id)
        }
    }

    fun toggleFavorite(item: VideoItemEntity) {
        viewModelScope.launch { repository.toggleFavorite(item) }
    }

    fun deleteVideo(id: Long) {
        viewModelScope.launch { repository.deleteItem(id) }
    }

    fun clearPlaybackHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepo.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setDynamicColor(enabled) }
    }

    fun setDefaultAspectMode(mode: AspectMode) {
        viewModelScope.launch { preferencesRepo.setDefaultAspectMode(mode) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepo.setDefaultSpeed(speed) }
    }

    fun setSeekIncrementSec(seconds: Int) {
        viewModelScope.launch { preferencesRepo.setSeekIncrementSec(seconds) }
    }

    fun setAutoResume(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setAutoResume(enabled) }
    }

    fun setGesturesEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setGesturesEnabled(enabled) }
    }

    fun setAutoEnterPip(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setAutoEnterPip(enabled) }
    }
}
