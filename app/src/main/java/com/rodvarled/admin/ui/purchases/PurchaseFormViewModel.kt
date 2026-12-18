package com.rodvarled.admin.ui.purchases

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.data.remote.dto.CostComponentSaveRequest
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.PurchaseDetail
import com.rodvarled.admin.data.remote.dto.PurchaseLineSaveRequest
import com.rodvarled.admin.data.remote.dto.PurchaseSaveRequest
import com.rodvarled.admin.data.remote.dto.PurchaseStatus
import com.rodvarled.admin.data.remote.dto.Supplier
import com.rodvarled.admin.data.remote.dto.costComponentLabel
import com.rodvarled.admin.data.repository.CatalogRepository
import com.rodvarled.admin.data.repository.PurchasesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Un renglón de la compra tal como se está capturando. */
data class PurchaseLineDraft(
    val key: Long,
    /** Id del renglón en el servidor; null si todavía no se ha guardado. */
    val id: Int? = null,
    val productId: Int,
    val productName: String,
    val variantId: Int?,
    val variantName: String?,
    val supplierModel: String = "",
    val description: String = "",
    val unit: String = "Set",
    val quantity: Int = 1,
    val priceUsd: Double = 0.0,
    /** 0 = que se calcule solo. */
    val manualCost: Double = 0.0
) {
    val title: String get() = listOfNotNull(productName, variantName?.takeIf { it.isNotBlank() }).joinToString(" · ")
}

/** Un concepto que explica parte del pago (envío, comisión…). */
data class CostComponentDraft(
    val key: Long,
    val kind: String,
    val description: String = "",
    val amountUsd: Double = 0.0,
    val amountMxn: Double = 0.0
)

data class PurchaseFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: String? = null,

    val products: List<ProductDetail> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),

    val supplierId: Int? = null,
    val reference: String = "",
    val paymentReference: String = "",
    val paymentMethod: String = "",
    val purchaseDate: String = todayIso(),
    /** Solo se edita en una compra que ya llegó. */
    val receivedDate: String? = null,
    val status: String? = null,
    val exchangeRate: Double = 0.0,
    val totalPaid: Double = 0.0,
    val notes: String = "",
    val lines: List<PurchaseLineDraft> = emptyList(),
    val components: List<CostComponentDraft> = emptyList(),

    /** Cómo quedaría el reparto con lo capturado (lo calcula el servidor, sin guardar). */
    val preview: PurchaseDetail? = null,
    val previewBusy: Boolean = false,
    val previewError: String? = null,

    val isSaving: Boolean = false,
    val error: String? = null,
    /** Id de la compra ya guardada: la pantalla se cierra o abre su detalle. */
    val savedId: Int? = null
) {
    val isReceived: Boolean get() = status == PurchaseStatus.RECEIVED

    /** Qué falta para poder guardar; null si ya se puede. */
    val problem: String? get() = when {
        supplierId == null -> "Elige el proveedor"
        lines.isEmpty() -> "Agrega lo que compraste"
        totalPaid <= 0.0 -> "Falta cuánto pagaste en total"
        lines.any { it.priceUsd <= 0.0 && it.manualCost <= 0.0 } -> "Falta el precio en dólares de una línea"
        components.any { it.amountUsd > 0.0 && it.amountMxn <= 0.0 } ->
            "Al concepto de ${costComponentLabel(components.first { it.amountUsd > 0.0 && it.amountMxn <= 0.0 }.kind).lowercase()} le faltan los pesos"
        else -> null
    }
}

@HiltViewModel
class PurchaseFormViewModel @Inject constructor(
    private val repository: PurchasesRepository,
    private val catalogRepository: CatalogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val purchaseId: Int? = savedStateHandle.get<Int>("id")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(PurchaseFormUiState(isEditing = purchaseId != null, isLoading = purchaseId != null))
    val uiState = _uiState.asStateFlow()

    private var nextKey = 1L
    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            catalogRepository.observeAllProducts().collect { products ->
                _uiState.value = _uiState.value.copy(products = products)
            }
        }
        viewModelScope.launch { catalogRepository.refresh() }
        refreshSuppliers()
        if (purchaseId != null) loadExisting(purchaseId)
    }

    // ---------- Carga ----------

    fun refreshSuppliers() {
        viewModelScope.launch {
            repository.getSuppliers().onSuccess { all ->
                val state = _uiState.value
                // Se ofrecen los activos y, si se edita, el proveedor que ya tenía la compra aunque se haya desactivado.
                val visible = all.filter { it.isActive || it.id == state.supplierId }
                val onlyOne = if (purchaseId == null && state.supplierId == null) visible.singleOrNull()?.id else null
                _uiState.value = state.copy(suppliers = visible, supplierId = state.supplierId ?: onlyOne)
                if (onlyOne != null) schedulePreview()
            }
        }
    }

    /** Vuelve a pedir la compra que se está editando (por ejemplo, tras un error de conexión). */
    fun retryLoad() {
        purchaseId?.let { loadExisting(it) }
    }

    private fun loadExisting(id: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, loadError = null)
            repository.getPurchase(id)
                .onSuccess { fill(it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, loadError = it.toUserMessage()) }
        }
    }

    private fun fill(purchase: PurchaseDetail) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            loadError = null,
            supplierId = purchase.supplierId,
            reference = purchase.reference.orEmpty(),
            paymentReference = purchase.paymentReference.orEmpty(),
            paymentMethod = purchase.paymentMethod.orEmpty(),
            purchaseDate = purchase.purchaseDate,
            receivedDate = purchase.receivedDate,
            status = purchase.status,
            exchangeRate = purchase.exchangeRate ?: 0.0,
            totalPaid = ChargeMath.round2(purchase.totalPaidMxn),
            notes = purchase.notes.orEmpty(),
            lines = purchase.lines.map {
                PurchaseLineDraft(
                    key = nextKey++,
                    id = it.id,
                    productId = it.productId,
                    productName = it.productName,
                    variantId = it.productBulbTypeId,
                    variantName = it.variantName,
                    supplierModel = it.supplierModel.orEmpty(),
                    description = it.description.orEmpty(),
                    unit = it.unitOfMeasure,
                    quantity = it.quantity,
                    priceUsd = it.unitPriceUsd,
                    manualCost = it.manualUnitCostMxn ?: 0.0
                )
            },
            components = purchase.costComponents.map {
                CostComponentDraft(
                    key = nextKey++,
                    kind = it.kind,
                    description = it.description.orEmpty(),
                    amountUsd = it.amountUsd ?: 0.0,
                    amountMxn = ChargeMath.round2(it.amountMxn)
                )
            },
            preview = purchase
        )
        // El servidor repite el cálculo con lo que ya había; así el costo por pieza se ve desde el inicio.
        schedulePreview()
    }

    // ---------- Datos generales ----------

    fun onSupplier(id: Int) = change { it.copy(supplierId = id) }
    fun onReference(value: String) = change { it.copy(reference = value) }
    fun onPaymentReference(value: String) = change { it.copy(paymentReference = value) }
    fun onPaymentMethod(value: String) = change { it.copy(paymentMethod = value) }
    fun onPurchaseDate(value: String) = change { it.copy(purchaseDate = value) }
    fun onReceivedDate(value: String) = change { it.copy(receivedDate = value) }
    fun onExchangeRate(value: Double) = change { it.copy(exchangeRate = value) }
    fun onTotalPaid(value: Double) = change { it.copy(totalPaid = value) }
    fun onNotes(value: String) = change { it.copy(notes = value) }

    // ---------- Renglones ----------

    /** Cada toque en el selector suma una pieza; si ese foco ya estaba, sube su cantidad. */
    fun addProduct(product: ProductDetail, variant: BulbTypeVariant?) {
        val state = _uiState.value
        val existing = state.lines.firstOrNull { it.productId == product.id && it.variantId == variant?.id }
        val lines = if (existing != null) {
            state.lines.map { if (it.key == existing.key) it.copy(quantity = (it.quantity + 1).coerceAtMost(MAX_QUANTITY)) else it }
        } else {
            state.lines + PurchaseLineDraft(
                key = nextKey++,
                productId = product.id,
                productName = product.name,
                variantId = variant?.id,
                variantName = variant?.bulbTypeName
            )
        }
        change { it.copy(lines = lines) }
    }

    fun countOf(productId: Int, variantId: Int?): Int =
        _uiState.value.lines.filter { it.productId == productId && it.variantId == variantId }.sumOf { it.quantity }

    fun updateLine(key: Long, transform: (PurchaseLineDraft) -> PurchaseLineDraft) =
        change { state -> state.copy(lines = state.lines.map { if (it.key == key) transform(it) else it }) }

    fun onQuantity(key: Long, quantity: Int) = updateLine(key) { it.copy(quantity = quantity.coerceIn(1, MAX_QUANTITY)) }
    fun onUnit(key: Long, unit: String) = updateLine(key) { it.copy(unit = unit) }
    fun onPriceUsd(key: Long, value: Double) = updateLine(key) { it.copy(priceUsd = value) }
    fun onManualCost(key: Long, value: Double) = updateLine(key) { it.copy(manualCost = value) }
    fun onSupplierModel(key: Long, value: String) = updateLine(key) { it.copy(supplierModel = value) }

    fun removeLine(key: Long) = change { state -> state.copy(lines = state.lines.filterNot { it.key == key }) }

    // ---------- Conceptos del pago ----------

    fun addComponent(kind: String) =
        change { it.copy(components = it.components + CostComponentDraft(key = nextKey++, kind = kind)) }

    fun updateComponent(key: Long, transform: (CostComponentDraft) -> CostComponentDraft) =
        change { state -> state.copy(components = state.components.map { if (it.key == key) transform(it) else it }) }

    fun onComponentKind(key: Long, kind: String) = updateComponent(key) { it.copy(kind = kind) }
    fun onComponentDescription(key: Long, value: String) = updateComponent(key) { it.copy(description = value) }
    fun onComponentMxn(key: Long, value: Double) = updateComponent(key) { it.copy(amountMxn = value) }

    /** Al escribir dólares, los pesos se calculan solos con el tipo de cambio; se pueden corregir a mano. */
    fun onComponentUsd(key: Long, value: Double) {
        val rate = _uiState.value.exchangeRate
        updateComponent(key) {
            it.copy(amountUsd = value, amountMxn = if (rate > 0.0) ChargeMath.round2(value * rate) else it.amountMxn)
        }
    }

    fun removeComponent(key: Long) = change { state -> state.copy(components = state.components.filterNot { it.key == key }) }

    // ---------- Guardar ----------

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val request = buildRequest(state)
        if (request == null) {
            _uiState.value = state.copy(error = state.problem ?: "Revisa lo que capturaste.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null)
            val result = if (purchaseId == null) repository.create(request) else repository.update(purchaseId, request)
            result
                .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, savedId = it.id) }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }

    // ---------- Internos ----------

    private fun change(transform: (PurchaseFormUiState) -> PurchaseFormUiState) {
        _uiState.value = transform(_uiState.value).copy(error = null)
        schedulePreview()
    }

    /** Pide al servidor el costo de cada pieza con lo capturado; espera un momento a que termines de escribir. */
    private fun schedulePreview() {
        previewJob?.cancel()
        val request = buildRequest(_uiState.value)
        if (request == null) {
            _uiState.value = _uiState.value.copy(previewBusy = false, previewError = null)
            return
        }
        previewJob = viewModelScope.launch {
            delay(PREVIEW_DELAY_MS)
            _uiState.value = _uiState.value.copy(previewBusy = true, previewError = null)
            repository.preview(request)
                .onSuccess { _uiState.value = _uiState.value.copy(previewBusy = false, preview = it, previewError = null) }
                .onFailure {
                    if (it is CancellationException) return@onFailure
                    _uiState.value = _uiState.value.copy(previewBusy = false, preview = null, previewError = it.toUserMessage())
                }
        }
    }

    private fun buildRequest(state: PurchaseFormUiState): PurchaseSaveRequest? {
        val supplierId = state.supplierId ?: return null
        if (state.lines.isEmpty() || state.totalPaid <= 0.0) return null
        return PurchaseSaveRequest(
            supplierId = supplierId,
            reference = state.reference.trim().ifBlank { null },
            paymentReference = state.paymentReference.trim().ifBlank { null },
            paymentMethod = state.paymentMethod.trim().ifBlank { null },
            purchaseDate = state.purchaseDate,
            receivedDate = if (state.isReceived) state.receivedDate else null,
            exchangeRate = state.exchangeRate.takeIf { it > 0.0 },
            totalPaidMxn = state.totalPaid,
            notes = state.notes.trim().ifBlank { null },
            lines = state.lines.map {
                PurchaseLineSaveRequest(
                    id = it.id,
                    productId = it.productId,
                    productBulbTypeId = it.variantId,
                    supplierModel = it.supplierModel.trim().ifBlank { null },
                    description = it.description.trim().ifBlank { null },
                    unitOfMeasure = it.unit,
                    quantity = it.quantity,
                    unitPriceUsd = it.priceUsd,
                    manualUnitCostMxn = it.manualCost.takeIf { cost -> cost > 0.0 }
                )
            },
            // Un renglón de concepto sin ningún monto se ignora en vez de marcar error.
            costComponents = state.components
                .filter { it.amountUsd > 0.0 || it.amountMxn > 0.0 }
                .map {
                    CostComponentSaveRequest(
                        kind = it.kind,
                        description = it.description.trim().ifBlank { null },
                        amountUsd = it.amountUsd.takeIf { usd -> usd > 0.0 },
                        amountMxn = it.amountMxn.takeIf { mxn -> mxn > 0.0 }
                    )
                }
        )
    }

    private companion object {
        const val MAX_QUANTITY = 100_000
        const val PREVIEW_DELAY_MS = 600L
    }
}
