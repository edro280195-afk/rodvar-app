package com.rodvarled.admin.ui.quotes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.PhoneUtils
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.QuoteItemDetail
import com.rodvarled.admin.data.remote.dto.QuoteSummary
import com.rodvarled.admin.data.repository.QuotesRepository
import com.rodvarled.admin.ui.components.formatMoney
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuoteDetailUiState(
    val isLoading: Boolean = true,
    val quote: QuoteSummary? = null,
    val items: List<QuoteItemDetail> = emptyList(),
    val error: String? = null,
    val actionInProgress: Boolean = false,
    val snackbarMessage: String? = null,
    val whatsAppUrlToOpen: String? = null
)

@HiltViewModel
class QuoteDetailViewModel @Inject constructor(
    private val repository: QuotesRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val quoteId: Int = checkNotNull(savedStateHandle["id"])

    private val _uiState = MutableStateFlow(QuoteDetailUiState())
    val uiState = _uiState.asStateFlow()

    /** Si ya hay datos en pantalla se actualizan por debajo (al regresar de agendar). */
    fun load() {
        viewModelScope.launch {
            val hasData = _uiState.value.quote != null
            _uiState.value = _uiState.value.copy(isLoading = !hasData, error = null)
            repository.getQuote(quoteId)
                .onSuccess { quote -> _uiState.value = _uiState.value.copy(isLoading = false, quote = quote) }
                .onFailure {
                    _uiState.value = if (hasData) {
                        _uiState.value.copy(isLoading = false, snackbarMessage = it.toUserMessage())
                    } else {
                        _uiState.value.copy(isLoading = false, error = it.toUserMessage())
                    }
                }
            repository.getItems(quoteId).onSuccess { _uiState.value = _uiState.value.copy(items = it) }
        }
    }

    fun updateStatus(status: String) {
        if (_uiState.value.actionInProgress) return
        _uiState.value = _uiState.value.copy(actionInProgress = true)
        viewModelScope.launch {
            repository.updateStatus(quoteId, status)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = "Cotización actualizada.")
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage()) }
        }
    }

    fun shareForApproval() {
        val quote = _uiState.value.quote ?: return
        if (_uiState.value.actionInProgress) return
        _uiState.value = _uiState.value.copy(actionInProgress = true)

        viewModelScope.launch {
            repository.share(quoteId)
                .onSuccess { shared ->
                    val firstName = shared.customerName.trim().substringBefore(' ')
                        .lowercase().replaceFirstChar { it.titlecase() }.ifBlank { "cliente" }
                    val message = "Hola, $firstName. Revisa y aprueba la cotización ${shared.folio} por ${formatMoney(shared.total)} aquí:\n${shared.portalUrl}"
                    _uiState.value = _uiState.value.copy(
                        actionInProgress = false,
                        quote = quote.copy(status = if (canShareQuote(quote.status)) "Pendiente" else quote.status),
                        whatsAppUrlToOpen = PhoneUtils.buildWhatsAppUrl(quote.customerPhone, message)
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage())
                }
        }
    }

    fun consumeWhatsAppUrl() {
        _uiState.value = _uiState.value.copy(whatsAppUrlToOpen = null)
    }

    fun consumeSnackbar() { _uiState.value = _uiState.value.copy(snackbarMessage = null) }
}
