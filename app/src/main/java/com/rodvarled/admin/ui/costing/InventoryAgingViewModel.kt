package com.rodvarled.admin.ui.costing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.InventoryAgingReport
import com.rodvarled.admin.data.remote.dto.InventoryAgingRow
import com.rodvarled.admin.data.remote.dto.OpeningLotRequest
import com.rodvarled.admin.data.repository.CostingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InventoryAgingUiState(
    val isLoading: Boolean = true,
    val report: InventoryAgingReport? = null,
    val expanded: Set<String> = emptySet(),
    /** Fila a la que se le pregunta si se cuadran sus lotes con la existencia. */
    val trimTarget: InventoryAgingRow? = null,
    /** Fila a la que se le está dando de alta un lote inicial. */
    val openingTarget: InventoryAgingRow? = null,
    val isWorking: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
class InventoryAgingViewModel @Inject constructor(
    private val repository: CostingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(InventoryAgingUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getInventoryAging()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, report = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun toggle(key: String) {
        val state = _uiState.value
        _uiState.value = state.copy(expanded = if (key in state.expanded) state.expanded - key else state.expanded + key)
    }

    fun askTrim(row: InventoryAgingRow?) { _uiState.value = _uiState.value.copy(trimTarget = row) }

    fun askOpening(row: InventoryAgingRow?) { _uiState.value = _uiState.value.copy(openingTarget = row) }

    fun dismissMessage() { _uiState.value = _uiState.value.copy(message = null, error = null) }

    fun confirmTrim() {
        val row = _uiState.value.trimTarget ?: return
        runAction(afterSuccess = { copy(trimTarget = null) }) {
            repository.trimLots(row.productId, row.productBulbTypeId)
        }
    }

    fun createOpeningLot(quantity: Int, unitCostMxn: Double, receivedDate: String?, isEstimate: Boolean) {
        val row = _uiState.value.openingTarget ?: return
        runAction(afterSuccess = { copy(openingTarget = null) }) {
            repository.createOpeningLot(
                OpeningLotRequest(
                    productId = row.productId,
                    productBulbTypeId = row.productBulbTypeId,
                    quantity = quantity,
                    unitCostMxn = unitCostMxn,
                    receivedDate = receivedDate,
                    isEstimate = isEstimate
                )
            )
        }
    }

    private fun runAction(
        afterSuccess: InventoryAgingUiState.() -> InventoryAgingUiState,
        call: suspend () -> Result<com.rodvarled.admin.data.remote.dto.LotRegularizationResult>
    ) {
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isWorking = true, error = null, message = null)
            call()
                .onSuccess { result ->
                    _uiState.value = _uiState.value.afterSuccess().copy(isWorking = false, message = result.message)
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isWorking = false, error = it.toUserMessage()) }
        }
    }
}
