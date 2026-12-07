package com.rodvarled.admin.ui.warranties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.WarrantySummary
import com.rodvarled.admin.data.repository.WarrantiesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Filtros de la lista; `null` significa todas. */
val WARRANTY_FILTERS: List<Pair<String, WarrantyState?>> = listOf(
    "Todas" to null,
    "Sin firmar" to WarrantyState.Unsigned,
    "Firmadas" to WarrantyState.Signed,
    "Vencidas" to WarrantyState.Expired,
    "Anuladas" to WarrantyState.Voided
)

data class WarrantiesListUiState(
    val isLoading: Boolean = true,
    val all: List<WarrantySummary> = emptyList(),
    val filtered: List<WarrantySummary> = emptyList(),
    val filter: WarrantyState? = null,
    val query: String = "",
    val error: String? = null
)

@HiltViewModel
class WarrantiesListViewModel @Inject constructor(
    private val repository: WarrantiesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WarrantiesListUiState())
    val uiState = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getWarranties()
                .onSuccess { list ->
                    _uiState.value = _uiState.value.copy(isLoading = false, all = list, filtered = applyFilters(list, _uiState.value.filter, _uiState.value.query))
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    /** Actualiza sin mostrar el círculo, al regresar de una garantía. */
    fun reload() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            repository.getWarranties().onSuccess { list ->
                _uiState.value = _uiState.value.copy(all = list, filtered = applyFilters(list, _uiState.value.filter, _uiState.value.query), error = null)
            }
        }
    }

    fun onFilterChange(filter: WarrantyState?) {
        _uiState.value = _uiState.value.copy(filter = filter, filtered = applyFilters(_uiState.value.all, filter, _uiState.value.query))
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query, filtered = applyFilters(_uiState.value.all, _uiState.value.filter, query))
    }

    private fun applyFilters(list: List<WarrantySummary>, filter: WarrantyState?, query: String): List<WarrantySummary> {
        var result = if (filter == null) list
        else list.filter { warrantyState(it.isActive, it.isSigned, it.warrantyEnd) == filter }
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            result = result.filter { it.customerName.lowercase().contains(q) || it.customerPhone.contains(q) || it.folio.lowercase().contains(q) }
        }
        return result
    }
}
