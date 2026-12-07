package com.rodvarled.admin.ui.warranties

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.data.remote.dto.CreateWarrantyClaimRequest
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.WarrantyDetail
import com.rodvarled.admin.data.repository.CatalogRepository
import com.rodvarled.admin.data.repository.WarrantiesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

const val WARRANTY_PORTAL_BASE_URL = "https://rodvarled.com/garantia/"

data class WarrantyDetailUiState(
    val isLoading: Boolean = true,
    val warranty: WarrantyDetail? = null,
    val error: String? = null,
    val actionInProgress: Boolean = false,
    val snackbarMessage: String? = null,
    val deleted: Boolean = false,
    val products: List<ProductDetail> = emptyList()
)

@HiltViewModel
class WarrantyDetailViewModel @Inject constructor(
    private val repository: WarrantiesRepository,
    private val catalogRepository: CatalogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val warrantyId: Int = checkNotNull(savedStateHandle["id"])

    private val _uiState = MutableStateFlow(WarrantyDetailUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            catalogRepository.getProducts()
                .onSuccess { products -> _uiState.value = _uiState.value.copy(products = products) }
        }
    }

    /** Si ya hay datos en pantalla se actualizan por debajo, sin volver a mostrar el círculo de carga. */
    fun load() {
        viewModelScope.launch {
            val hasData = _uiState.value.warranty != null
            _uiState.value = _uiState.value.copy(isLoading = !hasData, error = null)
            repository.getWarranty(warrantyId)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, warranty = it) }
                .onFailure {
                    _uiState.value = if (hasData) {
                        _uiState.value.copy(isLoading = false, snackbarMessage = it.toUserMessage())
                    } else {
                        _uiState.value.copy(isLoading = false, error = it.toUserMessage())
                    }
                }
        }
    }

    /** Hace un cambio en el servidor; `onSuccess` solo corre si salió bien. */
    private fun <T> runAction(successMessage: String, onSuccess: () -> Unit = {}, action: suspend () -> Result<T>) {
        if (_uiState.value.actionInProgress) return
        _uiState.value = _uiState.value.copy(actionInProgress = true)
        viewModelScope.launch {
            action()
                .onSuccess {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = successMessage)
                    load()
                    onSuccess()
                }
                .onFailure { _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage()) }
        }
    }

    fun revoke() = runAction("Garantía anulada.") { repository.revoke(warrantyId) }

    fun resetSignature(onSuccess: () -> Unit) =
        runAction("Firma borrada. Ya puede firmar de nuevo.", onSuccess) { repository.resetSignature(warrantyId) }

    fun signWarranty(signatureBase64: String, onSuccess: () -> Unit) =
        runAction("Garantía firmada.", onSuccess) { repository.sign(warrantyId, signatureBase64) }

    fun delete() {
        if (_uiState.value.actionInProgress) return
        _uiState.value = _uiState.value.copy(actionInProgress = true)
        viewModelScope.launch {
            repository.delete(warrantyId)
                .onSuccess { _uiState.value = _uiState.value.copy(actionInProgress = false, deleted = true) }
                .onFailure { _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage()) }
        }
    }

    fun createClaim(
        reason: String,
        product: ProductDetail?,
        variant: BulbTypeVariant?,
        quantity: Int,
        laborCost: Double,
        onSuccess: () -> Unit
    ) = runAction("Cambio registrado.", onSuccess) {
        repository.createClaim(
            warrantyId,
            CreateWarrantyClaimRequest(
                reason = reason,
                productId = product?.id,
                productBulbTypeId = variant?.id,
                quantity = quantity,
                laborCost = laborCost
            )
        )
    }

    fun consumeSnackbar() { _uiState.value = _uiState.value.copy(snackbarMessage = null) }
}
