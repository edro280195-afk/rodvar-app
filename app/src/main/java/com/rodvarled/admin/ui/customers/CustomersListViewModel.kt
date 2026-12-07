package com.rodvarled.admin.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.CustomerListItem
import com.rodvarled.admin.data.repository.CustomersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomersListUiState(
    val isLoading: Boolean = true,
    val customers: List<CustomerListItem> = emptyList(),
    val query: String = "",
    val error: String? = null
)

@HiltViewModel
class CustomersListViewModel @Inject constructor(
    private val repository: CustomersRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomersListUiState())
    val uiState = _uiState.asStateFlow()

    /** La lista completa guardada en el teléfono, para volver a ella al borrar la búsqueda. */
    private var saved: List<CustomerListItem> = emptyList()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeCustomers().collect { customers ->
                saved = customers
                if (_uiState.value.query.isBlank()) {
                    _uiState.value = _uiState.value.copy(customers = customers)
                }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.refresh().onFailure { _uiState.value = _uiState.value.copy(error = it.toUserMessage()) }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(customers = saved)
            return
        }
        searchJob = viewModelScope.launch {
            repository.search(query).onSuccess { _uiState.value = _uiState.value.copy(customers = it) }
        }
    }
}
