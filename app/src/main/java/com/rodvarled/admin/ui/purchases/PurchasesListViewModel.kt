package com.rodvarled.admin.ui.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.PurchaseStatus
import com.rodvarled.admin.data.remote.dto.PurchaseSummary
import com.rodvarled.admin.data.repository.PurchasesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Filtros de la lista; `null` significa todas. */
val PURCHASE_FILTERS: List<Pair<String, String?>> = listOf(
    "Todas" to null,
    "En camino" to PurchaseStatus.IN_TRANSIT,
    "Recibidas" to PurchaseStatus.RECEIVED,
    "Canceladas" to PurchaseStatus.CANCELLED
)

data class PurchasesListUiState(
    val isLoading: Boolean = true,
    val all: List<PurchaseSummary> = emptyList(),
    val filtered: List<PurchaseSummary> = emptyList(),
    val filter: String? = null,
    val error: String? = null
)

@HiltViewModel
class PurchasesListViewModel @Inject constructor(
    private val repository: PurchasesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PurchasesListUiState())
    val uiState = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getPurchases()
                .onSuccess { list ->
                    val state = _uiState.value
                    _uiState.value = state.copy(isLoading = false, all = list, filtered = applyFilter(list, state.filter))
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    /** Actualiza sin mostrar el círculo, al regresar de una compra. */
    fun reload() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            repository.getPurchases().onSuccess { list ->
                val state = _uiState.value
                _uiState.value = state.copy(all = list, filtered = applyFilter(list, state.filter), error = null)
            }
        }
    }

    fun onFilterChange(filter: String?) {
        val state = _uiState.value
        _uiState.value = state.copy(filter = filter, filtered = applyFilter(state.all, filter))
    }

    private fun applyFilter(list: List<PurchaseSummary>, filter: String?): List<PurchaseSummary> =
        if (filter == null) list else list.filter { it.status == filter }
}
