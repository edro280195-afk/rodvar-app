package com.rodvarled.admin.ui.quotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.QuoteSummary
import com.rodvarled.admin.data.repository.QuotesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuotesListUiState(
    val isLoading: Boolean = true,
    val all: List<QuoteSummary> = emptyList(),
    /** Null es "Todas". */
    val filter: QuoteStatus? = null,
    val query: String = "",
    val error: String? = null
) {
    /** Solo se ofrecen los filtros que tienen algo (y el que esté puesto). */
    val filters: List<QuoteStatus>
        get() {
            val present = all.map { quoteStatus(it.status) }.toSet()
            return QuoteStatus.entries.filter { it in present || it == filter }
        }

    val filtered: List<QuoteSummary>
        get() {
            val q = query.trim()
            return all.filter { quote ->
                (filter == null || quoteStatus(quote.status) == filter) &&
                    (q.isEmpty() || quote.customerName.contains(q, ignoreCase = true) || quote.folio.contains(q, ignoreCase = true))
            }
        }
}

@HiltViewModel
class QuotesListViewModel @Inject constructor(
    private val repository: QuotesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuotesListUiState())
    val uiState = _uiState.asStateFlow()

    /** La pantalla la llama cada vez que vuelve a verse. */
    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getQuotes()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, all = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun onFilterChange(filter: QuoteStatus?) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
    }
}
