package com.rodvarled.admin.ui.ads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.AdContentSummary
import com.rodvarled.admin.data.remote.dto.AdStatus
import com.rodvarled.admin.data.repository.AdsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Qué piezas se ven. "Activas" son todas menos las archivadas. */
enum class AdFilter(val label: String) {
    ACTIVE("Activas"),
    DRAFT("Borradores"),
    READY("Listas"),
    PUBLISHED("Publicadas"),
    ARCHIVED("Archivadas")
}

data class AdsUiState(
    val isLoading: Boolean = true,
    /** Piezas tal como las manda el servidor: las archivadas solo vienen cuando se pide ese filtro. */
    val loaded: List<AdContentSummary> = emptyList(),
    val filter: AdFilter = AdFilter.ACTIVE,
    val error: String? = null
) {
    val items: List<AdContentSummary>
        get() = when (filter) {
            AdFilter.ACTIVE, AdFilter.ARCHIVED -> loaded
            AdFilter.DRAFT -> loaded.filter { it.status == AdStatus.DRAFT }
            AdFilter.READY -> loaded.filter { it.status == AdStatus.READY }
            AdFilter.PUBLISHED -> loaded.filter { it.status == AdStatus.PUBLISHED }
        }

    fun countOf(filter: AdFilter): Int? = when (filter) {
        AdFilter.ARCHIVED -> null
        AdFilter.ACTIVE -> loaded.size.takeIf { this.filter != AdFilter.ARCHIVED }
        AdFilter.DRAFT -> loaded.count { it.status == AdStatus.DRAFT }.takeIf { this.filter != AdFilter.ARCHIVED }
        AdFilter.READY -> loaded.count { it.status == AdStatus.READY }.takeIf { this.filter != AdFilter.ARCHIVED }
        AdFilter.PUBLISHED -> loaded.count { it.status == AdStatus.PUBLISHED }.takeIf { this.filter != AdFilter.ARCHIVED }
    }
}

@HiltViewModel
class AdsViewModel @Inject constructor(
    private val repository: AdsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdsUiState())
    val uiState = _uiState.asStateFlow()

    /** La pantalla lo pide cada vez que se abre o se regresa a ella. */
    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val archived = _uiState.value.filter == AdFilter.ARCHIVED
            repository.getAll(status = if (archived) AdStatus.ARCHIVED else null)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, loaded = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun setFilter(filter: AdFilter) {
        val previous = _uiState.value.filter
        _uiState.value = _uiState.value.copy(filter = filter)
        // Las archivadas se piden aparte al servidor; entre los demás filtros basta con filtrar lo que ya está.
        if ((filter == AdFilter.ARCHIVED) != (previous == AdFilter.ARCHIVED)) load()
    }
}
