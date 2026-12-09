package eu.kliq.gallery.ui.albums

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kliq.gallery.data.GalleryDataSource
import eu.kliq.gallery.data.GallerySettings
import eu.kliq.gallery.domain.model.AlbumSortOrder
import eu.kliq.gallery.domain.model.AlbumsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class AlbumsViewModel(
    private val repository: GalleryDataSource,
    private val preferencesStore: GallerySettings,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AlbumsUiState(query = savedStateHandle[QUERY_KEY] ?: ""),
    )
    val uiState: StateFlow<AlbumsUiState> = _uiState.asStateFlow()
    private var lastVersion: String? = null

    init {
        viewModelScope.launch {
            preferencesStore.preferences.collect { preferences ->
                _uiState.update { it.copy(preferences = preferences) }
            }
        }
        refreshCatalog()
    }

    fun setQuery(query: String) {
        savedStateHandle[QUERY_KEY] = query
        _uiState.update { it.copy(query = query) }
    }

    fun setSortOrder(value: AlbumSortOrder) {
        viewModelScope.launch { preferencesStore.setSortOrder(value) }
    }

    fun setShowProgress(value: Boolean) {
        viewModelScope.launch { preferencesStore.setShowProgress(value) }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, hasError = false) }
            try {
                val albums = repository.fetchAlbums()
                _uiState.update { it.copy(albums = albums, isLoading = false, hasError = false) }
            } catch (error: IOException) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
            } catch (error: CancellationException) {
                throw error
            }
        }
    }

    fun checkVersionOnResume() {
        viewModelScope.launch {
            val version = try {
                repository.fetchVersion()
            } catch (error: IOException) {
                return@launch
            } catch (error: CancellationException) {
                throw error
            }
            val previousVersion = lastVersion
            lastVersion = version
            if (previousVersion != null && previousVersion != version) refreshCatalog()
        }
    }

    private companion object {
        const val QUERY_KEY = "gallery-search-query"
    }
}
