package com.rodvarled.admin.ui.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.StockMovement
import com.rodvarled.admin.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductDetailUiState(
    val isLoading: Boolean = true,
    val product: ProductDetail? = null,
    val movements: List<StockMovement> = emptyList(),
    val error: String? = null,
    val actionInProgress: Boolean = false,
    val snackbarMessage: String? = null,
    val deactivated: Boolean = false
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val repository: CatalogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val productId: Int = checkNotNull(savedStateHandle["id"])

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState = _uiState.asStateFlow()

    /** Si ya hay datos en pantalla se actualizan por debajo, sin volver a mostrar el círculo de carga. */
    fun load() {
        viewModelScope.launch {
            val hasData = _uiState.value.product != null
            _uiState.value = _uiState.value.copy(isLoading = !hasData, error = null)
            repository.getProduct(productId)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, product = it) }
                .onFailure {
                    _uiState.value = if (hasData) {
                        _uiState.value.copy(isLoading = false, snackbarMessage = it.toUserMessage())
                    } else {
                        _uiState.value.copy(isLoading = false, error = it.toUserMessage())
                    }
                }
            repository.getStockMovements(productId).onSuccess { _uiState.value = _uiState.value.copy(movements = it) }
        }
    }

    /** Corrección de existencias (rotura, conteo, devolución) con motivo y nota. La mercancía nueva se recibe aparte. */
    fun adjust(bulbTypeId: Int?, delta: Int, reason: String, note: String?) {
        if (delta == 0 || _uiState.value.actionInProgress) return
        _uiState.value = _uiState.value.copy(actionInProgress = true)
        viewModelScope.launch {
            repository.adjustStock(productId = productId, bulbTypeId = bulbTypeId, delta = delta, reason = reason, note = note)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = "Cantidad corregida.")
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage()) }
        }
    }

    fun deactivate() {
        if (_uiState.value.actionInProgress) return
        _uiState.value = _uiState.value.copy(actionInProgress = true)
        viewModelScope.launch {
            repository.deactivateProduct(productId)
                .onSuccess { _uiState.value = _uiState.value.copy(actionInProgress = false, deactivated = true) }
                .onFailure { _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage()) }
        }
    }

    fun consumeSnackbar() { _uiState.value = _uiState.value.copy(snackbarMessage = null) }
}
