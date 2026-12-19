package com.rodvarled.admin.ui.costing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.ApplyCostRequest
import com.rodvarled.admin.data.remote.dto.PendingCostGroup
import com.rodvarled.admin.data.remote.dto.PendingCostItem
import com.rodvarled.admin.data.remote.dto.PendingCostsResponse
import com.rodvarled.admin.data.remote.dto.SetItemCostRequest
import com.rodvarled.admin.data.repository.CostingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que el dueño va capturando para un grupo (producto y medida) antes de aplicarlo. */
data class CostInput(val unitCost: Double = 0.0, val isEstimate: Boolean = true)

/** Un solo renglón que se está corrigiendo en el cuadro de edición. */
data class ItemEdit(val group: PendingCostGroup, val item: PendingCostItem)

data class PendingCostsUiState(
    val isLoading: Boolean = true,
    /** Falso: ventas sin costo. Verdadero: ventas con costo aproximado por confirmar. */
    val estimated: Boolean = false,
    val data: PendingCostsResponse? = null,
    val inputs: Map<String, CostInput> = emptyMap(),
    val expanded: Set<String> = emptySet(),
    val applyingKey: String? = null,
    val itemEdit: ItemEdit? = null,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
class PendingCostsViewModel @Inject constructor(
    private val repository: CostingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PendingCostsUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        val estimated = _uiState.value.estimated
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getPending(estimated)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, data = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun showEstimated(estimated: Boolean) {
        if (estimated == _uiState.value.estimated) return
        _uiState.value = _uiState.value.copy(estimated = estimated, inputs = emptyMap(), expanded = emptySet(), message = null)
        load()
    }

    fun toggle(key: String) {
        val state = _uiState.value
        _uiState.value = state.copy(expanded = if (key in state.expanded) state.expanded - key else state.expanded + key)
    }

    fun onCost(key: String, value: Double) = updateInput(key) { it.copy(unitCost = value) }

    fun onEstimate(key: String, isEstimate: Boolean) = updateInput(key) { it.copy(isEstimate = isEstimate) }

    fun useSuggested(group: PendingCostGroup) {
        val suggested = group.suggestedUnitCostMxn ?: return
        updateInput(group.key) { it.copy(unitCost = suggested) }
    }

    private fun updateInput(key: String, change: (CostInput) -> CostInput) {
        val state = _uiState.value
        _uiState.value = state.copy(inputs = state.inputs + (key to change(state.inputs[key] ?: CostInput())))
    }

    fun dismissMessage() { _uiState.value = _uiState.value.copy(message = null, error = null) }

    fun apply(group: PendingCostGroup) {
        val state = _uiState.value
        val input = state.inputs[group.key] ?: return
        if (state.applyingKey != null || input.unitCost < 0.0) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(applyingKey = group.key, error = null, message = null)
            repository.applyCost(
                ApplyCostRequest(
                    productId = group.productId,
                    productBulbTypeId = group.productBulbTypeId,
                    unitCostMxn = input.unitCost,
                    isEstimate = input.isEstimate,
                    itemIds = group.items.map { it.itemId }
                )
            )
                .onSuccess { result ->
                    _uiState.value = _uiState.value.copy(
                        applyingKey = null,
                        inputs = _uiState.value.inputs - group.key,
                        message = "Listo: ${piecesText(result.updatedQuantity)} de ${group.title} quedaron con costo ${formatCostText(result.unitCostMxn)}."
                    )
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(applyingKey = null, error = it.toUserMessage()) }
        }
    }

    fun editItem(edit: ItemEdit?) { _uiState.value = _uiState.value.copy(itemEdit = edit) }

    fun saveItem(unitCost: Double, isEstimate: Boolean) {
        val edit = _uiState.value.itemEdit ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(applyingKey = "item/${edit.item.itemId}", error = null, message = null)
            repository.setItemCost(edit.item.itemId, SetItemCostRequest(unitCost, isEstimate))
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        applyingKey = null,
                        itemEdit = null,
                        message = "Listo: ${edit.item.folio} quedó con costo ${formatCostText(it.unitCostMxn)}."
                    )
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(applyingKey = null, error = it.toUserMessage()) }
        }
    }

    private fun formatCostText(value: Double): String = "$" + "%,.2f".format(java.util.Locale.US, value)
}
