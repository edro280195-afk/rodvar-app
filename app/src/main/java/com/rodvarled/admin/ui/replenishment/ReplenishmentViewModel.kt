package com.rodvarled.admin.ui.replenishment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.ReplenishmentOverview
import com.rodvarled.admin.data.remote.dto.ReplenishmentProduct
import com.rodvarled.admin.data.remote.dto.ReplenishmentRow
import com.rodvarled.admin.data.remote.dto.ReplenishmentStatus
import com.rodvarled.admin.data.remote.dto.SaveProductReplenishmentRequest
import com.rodvarled.admin.data.remote.dto.SaveReplenishmentSettingsRequest
import com.rodvarled.admin.data.repository.ReplenishmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ReplenishmentFilter { TO_ORDER, URGENT, ALL }

data class ReplenishmentUiState(
    val isLoading: Boolean = true,
    val overview: ReplenishmentOverview? = null,
    val filter: ReplenishmentFilter = ReplenishmentFilter.TO_ORDER,
    /** Cantidades que el dueño ajustó a mano; lo que no está aquí usa lo sugerido. */
    val adjusted: Map<String, Int> = emptyMap(),
    val message: String? = null,
    val error: String? = null,
    // Plazo y colchón generales
    val editingSettings: Boolean = false,
    val leadText: String = "",
    val bufferText: String = "",
    // Ajustes de un producto
    val editingProduct: ReplenishmentProduct? = null,
    val productReplenished: Boolean = true,
    val productLeadText: String = "",
    val productBufferText: String = "",
    val productNotes: String = "",
    val isSaving: Boolean = false,
    val formError: String? = null
) {
    fun quantityOf(row: ReplenishmentRow): Int = adjusted[row.key] ?: row.suggestedPieces

    /** Productos activos según el filtro; el servidor ya los manda del más urgente al menos. */
    val products: List<ReplenishmentProduct>
        get() {
            val all = overview?.products.orEmpty().filter { it.isActive }
            return when (filter) {
                ReplenishmentFilter.ALL -> all
                ReplenishmentFilter.URGENT -> all.filter {
                    it.isReplenished && it.rows.any { row -> row.status == ReplenishmentStatus.OUT_OF_STOCK || row.status == ReplenishmentStatus.ORDER_NOW }
                }
                ReplenishmentFilter.TO_ORDER -> all.filter { it.isReplenished && it.rows.any { row -> quantityOf(row) > 0 } }
            }
        }

    val allRows: List<ReplenishmentRow>
        get() = overview?.products.orEmpty().filter { it.isActive && it.isReplenished }.flatMap { it.rows }

    val totals: OrderTotals get() = orderTotals(allRows, ::quantityOf)

    val toOrderCount: Int
        get() = overview?.products.orEmpty().count { it.isActive && it.isReplenished && it.rows.any { row -> quantityOf(row) > 0 } }

    val urgentProducts: Int
        get() = overview?.products.orEmpty().count {
            it.isActive && it.isReplenished && it.rows.any { row -> row.status == ReplenishmentStatus.OUT_OF_STOCK || row.status == ReplenishmentStatus.ORDER_NOW }
        }
}

@HiltViewModel
class ReplenishmentViewModel @Inject constructor(
    private val repository: ReplenishmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReplenishmentUiState())
    val uiState = _uiState.asStateFlow()

    /** La pantalla lo pide cada vez que se abre o se regresa a ella. Las cantidades que ajustaste se conservan. */
    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getOverview()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, overview = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun setFilter(filter: ReplenishmentFilter) { _uiState.value = _uiState.value.copy(filter = filter) }

    fun dismissMessage() { _uiState.value = _uiState.value.copy(message = null, error = null) }

    // ------------------------------------------------------------------ cantidades a pedir

    fun changeQuantity(row: ReplenishmentRow, delta: Int) {
        val state = _uiState.value
        _uiState.value = state.copy(adjusted = adjustQuantity(state.adjusted, row, delta))
    }

    fun resetQuantities() { _uiState.value = _uiState.value.copy(adjusted = emptyMap()) }

    // ------------------------------------------------------------------ plazo y colchón generales

    fun openSettings() {
        val settings = _uiState.value.overview?.settings ?: return
        _uiState.value = _uiState.value.copy(
            editingSettings = true,
            leadText = settings.customLeadTimeDays?.toString().orEmpty(),
            bufferText = settings.customBufferDays?.toString().orEmpty(),
            formError = null
        )
    }

    fun closeSettings() { _uiState.value = _uiState.value.copy(editingSettings = false, formError = null) }

    fun onLeadChange(value: String) { _uiState.value = _uiState.value.copy(leadText = value.filter { it.isDigit() }.take(3), formError = null) }
    fun onBufferChange(value: String) { _uiState.value = _uiState.value.copy(bufferText = value.filter { it.isDigit() }.take(3), formError = null) }

    fun saveSettings() {
        val state = _uiState.value
        if (state.isSaving) return
        val lead = parseDaysInput(state.leadText)
        val buffer = parseDaysInput(state.bufferText)
        val problem = when {
            lead == -1 || buffer == -1 -> "Escribe solo números de días."
            lead != null && lead !in 1..365 -> "El plazo de entrega va de 1 a 365 días."
            buffer != null && buffer !in 0..365 -> "El colchón va de 0 a 365 días."
            else -> null
        }
        if (problem != null) {
            _uiState.value = state.copy(formError = problem)
            return
        }
        _uiState.value = state.copy(isSaving = true, formError = null)
        viewModelScope.launch {
            repository.saveSettings(SaveReplenishmentSettingsRequest(lead, buffer))
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, editingSettings = false, message = "Plazos guardados.")
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, formError = it.toUserMessage()) }
        }
    }

    // ------------------------------------------------------------------ un producto

    fun openProduct(product: ReplenishmentProduct) {
        _uiState.value = _uiState.value.copy(
            editingProduct = product,
            productReplenished = product.isReplenished,
            productLeadText = product.customLeadTimeDays?.toString().orEmpty(),
            productBufferText = product.customBufferDays?.toString().orEmpty(),
            productNotes = product.notes.orEmpty(),
            formError = null
        )
    }

    fun closeProduct() { _uiState.value = _uiState.value.copy(editingProduct = null, formError = null) }

    fun onProductReplenishedChange(value: Boolean) { _uiState.value = _uiState.value.copy(productReplenished = value, formError = null) }
    fun onProductLeadChange(value: String) { _uiState.value = _uiState.value.copy(productLeadText = value.filter { it.isDigit() }.take(3), formError = null) }
    fun onProductBufferChange(value: String) { _uiState.value = _uiState.value.copy(productBufferText = value.filter { it.isDigit() }.take(3), formError = null) }
    fun onProductNotesChange(value: String) { _uiState.value = _uiState.value.copy(productNotes = value.take(1000), formError = null) }

    fun saveProduct() {
        val state = _uiState.value
        val product = state.editingProduct ?: return
        if (state.isSaving) return
        val lead = parseDaysInput(state.productLeadText)
        val buffer = parseDaysInput(state.productBufferText)
        val problem = when {
            lead == -1 || buffer == -1 -> "Escribe solo números de días."
            lead != null && lead !in 1..365 -> "El plazo de entrega va de 1 a 365 días."
            buffer != null && buffer !in 0..365 -> "El colchón va de 0 a 365 días."
            else -> null
        }
        if (problem != null) {
            _uiState.value = state.copy(formError = problem)
            return
        }
        _uiState.value = state.copy(isSaving = true, formError = null)
        viewModelScope.launch {
            val request = SaveProductReplenishmentRequest(
                isReplenished = state.productReplenished,
                leadTimeDays = lead,
                bufferDays = buffer,
                notes = state.productNotes.trim().ifBlank { null }
            )
            repository.saveProduct(product.productId, request)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, editingProduct = null, message = "${product.productName}: guardado.")
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, formError = it.toUserMessage()) }
        }
    }
}
