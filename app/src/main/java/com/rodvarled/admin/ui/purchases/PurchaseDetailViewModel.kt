package com.rodvarled.admin.ui.purchases

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.ChangeLogEntry
import com.rodvarled.admin.data.remote.dto.PurchaseDetail
import com.rodvarled.admin.data.repository.PurchasesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PurchaseDetailUiState(
    val isLoading: Boolean = true,
    val purchase: PurchaseDetail? = null,
    val error: String? = null,
    /** Recibiendo, cancelando o reabriendo. */
    val isWorking: Boolean = false,
    val actionError: String? = null,
    /** null = todavía no se pidió el historial. */
    val history: List<ChangeLogEntry>? = null,
    val historyLoading: Boolean = false,
    val historyError: String? = null
)

@HiltViewModel
class PurchaseDetailViewModel @Inject constructor(
    private val repository: PurchasesRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val purchaseId: Int = savedStateHandle.get<Int>("id") ?: -1

    private val _uiState = MutableStateFlow(PurchaseDetailUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = _uiState.value.purchase == null, error = null)
            repository.getPurchase(purchaseId)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, purchase = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
            // Si el historial ya estaba abierto, se refresca junto con la compra.
            if (_uiState.value.history != null) loadHistory()
        }
    }

    /** Al regresar de editar: trae lo nuevo sin tapar la pantalla con el círculo. */
    fun reload() {
        if (_uiState.value.isLoading || _uiState.value.isWorking) return
        load()
    }

    fun receive(receivedDate: String) = runAction { repository.receive(purchaseId, receivedDate) }

    fun cancel() = runAction { repository.cancel(purchaseId) }

    fun reopen() = runAction { repository.reopen(purchaseId) }

    fun dismissActionError() {
        _uiState.value = _uiState.value.copy(actionError = null)
    }

    fun loadHistory() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(historyLoading = true, historyError = null)
            repository.getChangeLog(purchaseId)
                .onSuccess { _uiState.value = _uiState.value.copy(historyLoading = false, history = it) }
                .onFailure { _uiState.value = _uiState.value.copy(historyLoading = false, historyError = it.toUserMessage()) }
        }
    }

    fun hideHistory() {
        _uiState.value = _uiState.value.copy(history = null, historyError = null)
    }

    private fun runAction(block: suspend () -> Result<PurchaseDetail>) {
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isWorking = true, actionError = null)
            block()
                .onSuccess { _uiState.value = _uiState.value.copy(isWorking = false, purchase = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isWorking = false, actionError = it.toUserMessage()) }
            if (_uiState.value.history != null) loadHistory()
        }
    }
}
