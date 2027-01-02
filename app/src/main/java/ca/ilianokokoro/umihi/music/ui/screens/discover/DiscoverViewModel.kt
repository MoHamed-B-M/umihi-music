package ca.ilianokokoro.umihi.music.ui.screens.discover

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.ilianokokoro.umihi.music.core.helpers.LogHelper.printe
import ca.ilianokokoro.umihi.music.core.managers.PlayerManager
import ca.ilianokokoro.umihi.music.data.repositories.DatastoreRepository
import ca.ilianokokoro.umihi.music.data.repositories.DiscoverRepository
import ca.ilianokokoro.umihi.music.data.repositories.DownloadRepository
import ca.ilianokokoro.umihi.music.models.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DiscoverViewModel(application: Application) : AndroidViewModel(application) {
    private val datastoreRepository = DatastoreRepository(application)
    private val discoverRepository = DiscoverRepository()
    private val downloadRepository = DownloadRepository(application)

    private val _uiState = MutableStateFlow(DiscoverState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            datastoreRepository.cookies.collect { cookies ->
                val wasLoggedIn = _uiState.value.isLoggedIn
                val isLoggedIn = !cookies.isEmpty()
                _uiState.update { it.copy(isLoggedIn = isLoggedIn) }
                if (isLoggedIn && !wasLoggedIn) {
                    load()
                } else if (!isLoggedIn) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            chips = emptyList(),
                            sections = emptyList(),
                            continuation = null,
                            error = null,
                        )
                    }
                }
            }
        }
    }

    fun load(
        params: String? = null,
        selectedChipId: String? = null,
        refreshing: Boolean = false,
    ) {
        viewModelScope.launch {
            try {
                val settings = datastoreRepository.getSettings()
                if (settings.offlineMode || settings.cookies.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            isLoggedIn = settings.cookies.isNotEmpty(),
                            chips = emptyList(),
                            sections = emptyList(),
                            continuation = null,
                            error = null,
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isLoading = !refreshing && it.sections.isEmpty(),
                        isRefreshing = refreshing,
                        isLoadingMore = false,
                        isLoggedIn = true,
                        error = null,
                        selectedChipId = selectedChipId,
                    )
                }
                val page = discoverRepository.loadHome(settings, params)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        chips = page.chips,
                        sections = page.sections,
                        continuation = page.continuation,
                    )
                }
            } catch (ex: Exception) {
                printe(message = "[Discover] Failed to load home feed", exception = ex)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        error = ex,
                    )
                }
            }
        }
    }

    fun refresh() {
        val state = _uiState.value
        val chip = state.chips.firstOrNull { it.id == state.selectedChipId }
        load(params = chip?.params, selectedChipId = chip?.id, refreshing = true)
    }

    fun selectChip(chip: DiscoverChip) {
        if (_uiState.value.selectedChipId == chip.id) {
            load(params = null, selectedChipId = null)
        } else {
            load(params = chip.params, selectedChipId = chip.id)
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val continuation = state.continuation ?: return
        if (state.isLoadingMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val settings = datastoreRepository.getSettings()
                val page = discoverRepository.loadMore(settings, continuation)
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        sections = it.sections + page.sections,
                        continuation = page.continuation,
                    )
                }
            } catch (ex: Exception) {
                printe(message = "[Discover] Failed to load more sections", exception = ex)
                _uiState.update {
                    it.copy(isLoadingMore = false, continuation = null)
                }
            }
        }
    }

    fun playSongs(songs: List<Song>, index: Int) {
        PlayerManager.requestPlayerOpen()
        PlayerManager.playQueue(
            mediaItems = songs.map { it.mediaItem },
            startIndex = index,
        )
    }

    fun shuffleSongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        PlayerManager.requestPlayerOpen()
        PlayerManager.playQueue(mediaItems = songs.shuffled().map { it.mediaItem })
    }

    fun playNext(song: Song) = PlayerManager.addNext(song)
    fun addToQueue(song: Song) = PlayerManager.addToQueue(song)
    fun startMix(song: Song) {
        PlayerManager.requestPlayerOpen()
        PlayerManager.playMix(song)
    }

    fun downloadSong(song: Song) {
        viewModelScope.launch {
            val settings = datastoreRepository.getSettings()
            downloadRepository.downloadSong(song, settings.downloadOnMetered)
        }
    }

    fun deleteSongDownload(song: Song) {
        if (!song.downloaded) return
        viewModelScope.launch {
            downloadRepository.deleteSong(song)
        }
    }

    companion object {
        fun Factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DiscoverViewModel(application)
            }
        }
    }
}
