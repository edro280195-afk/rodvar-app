package com.rodvarled.admin.ui.financing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.FinancingDetail
import com.rodvarled.admin.data.remote.dto.PayInstallmentRequest
import com.rodvarled.admin.data.remote.dto.SaveInstallmentRequest
import com.rodvarled.admin.data.repository.FinancingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FinancingDetailUiState(
    val isLoading: Boolean = true,
    val detail: FinancingDetail? = null,
    val error: String? = null,
    /** Mientras se guarda un pago, un cambio o se quita el plan. */
    val isWorking: Boolean = false,
    val actionError: String? = null
)

@HiltViewModel
class FinancingDetailViewModel @Inject constructor(
    private val repository: FinancingRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val purchaseId: Int = savedStateHandle.get<Int>("id") ?: 0

    private val _uiState = MutableStateFlow(FinancingDetailUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getPurchase(purchaseId)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, detail = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    /** Al regresar del plan se ponen al día los números sin tapar la pantalla con la rueda de carga. */
    fun reload() {
        if (_uiState.value.detail == null) return load()
        viewModelScope.launch {
            repository.getPurchase(purchaseId).onSuccess { _uiState.value = _uiState.value.copy(detail = it) }
        }
    }

    fun pay(installmentId: Int, paidOn: String?, amount: Double?, onDone: () -> Unit) =
        act(onDone) { repository.pay(installmentId, PayInstallmentRequest(paidOn, amount)) }

    fun saveInstallment(installmentId: Int, amount: Double, dueDate: String?, notes: String?, onDone: () -> Unit) =
        act(onDone) { repository.saveInstallment(installmentId, SaveInstallmentRequest(amount, dueDate, notes?.trim()?.ifBlank { null })) }

    fun unpay(installmentId: Int, onDone: () -> Unit) = act(onDone) { repository.unpay(installmentId) }

    fun deletePlan(onDone: () -> Unit) = act(onDone) { repository.deletePlan(purchaseId) }

    fun dismissActionError() { _uiState.value = _uiState.value.copy(actionError = null) }

    private fun act(onDone: () -> Unit, block: suspend () -> Result<FinancingDetail>) {
        if (_uiState.value.isWorking) return
        _uiState.value = _uiState.value.copy(isWorking = true, actionError = null)
        viewModelScope.launch {
            block()
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isWorking = false, detail = it)
                    onDone()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isWorking = false, actionError = it.toUserMessage()) }
        }
    }
}
