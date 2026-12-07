package com.rodvarled.admin.ui.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.CreateGalleryItemRequest
import com.rodvarled.admin.data.remote.dto.GalleryItemDto
import com.rodvarled.admin.data.remote.dto.UpdateGalleryMetadataRequest
import com.rodvarled.admin.data.repository.GalleryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GalleryUiState(
    val isLoading: Boolean = true,
    val items: List<GalleryItemDto> = emptyList(),
    val error: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    /** Sube cada vez que se publica una foto, para cerrar la hoja. */
    val savedCount: Int = 0
)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val repository: GalleryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getAll()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, items = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun toggleFeatured(item: GalleryItemDto) = change(item.copy(isFeatured = !item.isFeatured))

    fun toggleActive(item: GalleryItemDto) = change(item.copy(isActive = !item.isActive))

    private fun change(updated: GalleryItemDto) {
        viewModelScope.launch {
            repository.updateMetadata(updated.id, UpdateGalleryMetadataRequest(updated.title, updated.isFeatured, updated.isActive))
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        error = null,
                        items = _uiState.value.items.map { if (it.id == updated.id) updated else it }
                    )
                }
                .onFailure { _uiState.value = _uiState.value.copy(error = it.toUserMessage()) }
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            repository.delete(id)
                .onSuccess { _uiState.value = _uiState.value.copy(error = null, items = _uiState.value.items.filterNot { it.id == id }) }
                .onFailure { _uiState.value = _uiState.value.copy(error = it.toUserMessage()) }
        }
    }

    fun create(title: String?, beforeBase64: String?, afterBase64: String) {
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(isSaving = true, saveError = null)
        viewModelScope.launch {
            repository.create(CreateGalleryItemRequest(title, beforeBase64, afterBase64))
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, savedCount = _uiState.value.savedCount + 1)
                    refresh()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, saveError = it.toUserMessage()) }
        }
    }

    fun clearSaveError() { _uiState.value = _uiState.value.copy(saveError = null) }
}
