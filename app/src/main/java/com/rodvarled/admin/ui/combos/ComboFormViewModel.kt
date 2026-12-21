package com.rodvarled.admin.ui.combos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.ComboSuggestion
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.SaveComboItemRequest
import com.rodvarled.admin.data.remote.dto.SaveComboRequest
import com.rodvarled.admin.data.repository.CatalogRepository
import com.rodvarled.admin.data.repository.StrategyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Una parte del combo tal como se ve en el formulario. `variantId` nulo = la medida se escoge al vender. */
data class ComboFormItem(
    val key: String,
    val productId: Int,
    val productName: String,
    val variantId: Int?,
    val variantName: String?,
    val productHasVariants: Boolean,
    val quantity: Int
) {
    val label: String
        get() = when {
            !variantName.isNullOrBlank() -> "$productName · $variantName"
            productHasVariants -> "$productName · medida al venderlo"
            else -> productName
        }
}

data class ComboFormUiState(
    val isLoading: Boolean = true,
    /** Nulo = combo nuevo. */
    val comboId: Int? = null,
    val name: String = "",
    val description: String = "",
    val priceText: String = "",
    val isActive: Boolean = true,
    /** Fechas de vigencia como `yyyy-MM-dd`; nulas = sin límite. */
    val startsOn: String? = null,
    val endsOn: String? = null,
    val items: List<ComboFormItem> = emptyList(),
    val products: List<ProductDetail> = emptyList(),
    /** Lo que calcula el servidor con lo capturado: ahorro y margen en vivo. */
    val preview: Combo? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
) {
    val price: Double? get() = priceText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val pieces: Int get() = items.sumOf { it.quantity }
    val isEditing: Boolean get() = comboId != null
}

@HiltViewModel
class ComboFormViewModel @Inject constructor(
    private val repository: StrategyRepository,
    private val catalogRepository: CatalogRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val editingId: Int? = savedStateHandle.get<Int>("id")?.takeIf { it > 0 }
    private val suggestionIndex: Int = savedStateHandle.get<Int>("suggestion") ?: -1

    private val _uiState = MutableStateFlow(ComboFormUiState(comboId = editingId))
    val uiState = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val products = catalogRepository.getProducts().getOrNull().orEmpty().filter { it.isActive }
            _uiState.value = _uiState.value.copy(products = products)

            when {
                editingId != null -> repository.getCombo(editingId)
                    .onSuccess { fillFrom(it, products) }
                    .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }

                suggestionIndex >= 0 -> repository.getSuggestions()
                    .onSuccess { list ->
                        list.getOrNull(suggestionIndex)?.let { fillFrom(it, products) }
                        _uiState.value = _uiState.value.copy(isLoading = false)
                        schedulePreview()
                    }
                    .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }

                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    private fun fillFrom(combo: Combo, products: List<ProductDetail>) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            name = combo.name,
            description = combo.description.orEmpty(),
            priceText = ChargeMath.formatInput(combo.price),
            isActive = combo.isActive,
            startsOn = combo.startsAt?.take(10),
            endsOn = combo.endsAt?.take(10),
            items = combo.items.map { item ->
                ComboFormItem(
                    key = UUID.randomUUID().toString(),
                    productId = item.productId,
                    productName = item.productName,
                    variantId = item.productBulbTypeId,
                    variantName = item.variantName,
                    productHasVariants = products.firstOrNull { it.id == item.productId }?.variants?.isNotEmpty() == true,
                    quantity = item.quantity
                )
            },
            preview = combo
        )
    }

    /** Parte de una sugerencia: los focos y el precio con el que ya los cobras; las medidas se escogen al vender. */
    private fun fillFrom(suggestion: ComboSuggestion, products: List<ProductDetail>) {
        _uiState.value = _uiState.value.copy(
            name = suggestion.suggestedName,
            priceText = ChargeMath.formatInput(suggestion.suggestedPrice),
            items = suggestion.items.map { item ->
                ComboFormItem(
                    key = UUID.randomUUID().toString(),
                    productId = item.productId,
                    productName = item.productName,
                    variantId = null,
                    variantName = null,
                    productHasVariants = products.firstOrNull { it.id == item.productId }?.variants?.isNotEmpty() == true,
                    quantity = item.quantity
                )
            }
        )
    }

    private fun edit(change: ComboFormUiState.() -> ComboFormUiState) {
        _uiState.value = _uiState.value.change().copy(error = null)
        schedulePreview()
    }

    fun onNameChange(value: String) = edit { copy(name = value.take(120)) }
    fun onDescriptionChange(value: String) = edit { copy(description = value.take(500)) }
    fun onPriceChange(value: String) = edit { copy(priceText = value.filter { it.isDigit() || it == '.' }.take(9)) }
    fun onActiveChange(value: Boolean) = edit { copy(isActive = value) }
    fun onStartsChange(value: String?) = edit { copy(startsOn = value) }
    fun onEndsChange(value: String?) = edit { copy(endsOn = value) }

    /** Agrega un foco; si ya estaba (misma medida) solo suma una pieza. */
    fun addProduct(product: ProductDetail, variant: BulbTypeVariant?) = edit {
        val existing = items.firstOrNull { it.productId == product.id && it.variantId == variant?.id }
        val next = if (existing != null) {
            items.map { if (it === existing) it.copy(quantity = it.quantity + 1) else it }
        } else {
            items + ComboFormItem(
                key = UUID.randomUUID().toString(),
                productId = product.id,
                productName = product.name,
                variantId = variant?.id,
                variantName = variant?.bulbTypeName?.takeIf { it.isNotBlank() },
                productHasVariants = product.variants.isNotEmpty(),
                quantity = 1
            )
        }
        copy(items = next)
    }

    fun onQuantityChange(key: String, quantity: Int) = edit {
        if (quantity < 1) this else copy(items = items.map { if (it.key == key) it.copy(quantity = quantity.coerceAtMost(100)) else it })
    }

    fun removeItem(key: String) = edit { copy(items = items.filterNot { it.key == key }) }

    private fun request(state: ComboFormUiState, price: Double) = SaveComboRequest(
        name = state.name.trim(),
        description = state.description.trim().ifBlank { null },
        price = price,
        startsAt = state.startsOn?.let { "${it}T00:00:00Z" },
        endsAt = state.endsOn?.let { "${it}T23:59:59Z" },
        isActive = state.isActive,
        items = state.items.map { SaveComboItemRequest(it.productId, it.variantId, it.quantity) }
    )

    /** Pide al servidor ahorro y margen con lo capturado (con una pausa para no preguntar en cada letra). */
    private fun schedulePreview() {
        previewJob?.cancel()
        val state = _uiState.value
        val price = state.price
        if (price == null || state.pieces < 2) {
            _uiState.value = state.copy(preview = null)
            return
        }
        previewJob = viewModelScope.launch {
            delay(450)
            repository.previewCombo(request(state, price), editingId)
                .onSuccess { _uiState.value = _uiState.value.copy(preview = it) }
                // Si la vista previa no se puede (por ejemplo, falta algo), se quita; el aviso real sale al guardar.
                .onFailure { _uiState.value = _uiState.value.copy(preview = null) }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val price = state.price
        val problem = when {
            state.name.isBlank() -> "Ponle un nombre al combo."
            state.items.isEmpty() -> "Agrega los focos del combo."
            state.pieces < 2 -> "Un combo junta al menos 2 piezas."
            price == null -> "Pon el precio del combo."
            state.startsOn != null && state.endsOn != null && state.endsOn < state.startsOn -> "La fecha final no puede ser antes de la inicial."
            else -> null
        }
        if (price == null || problem != null) {
            _uiState.value = state.copy(error = problem)
            return
        }
        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            val body = request(state, price)
            val result = if (editingId != null) repository.updateCombo(editingId, body) else repository.createCombo(body)
            result
                .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, saved = true) }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }
}
