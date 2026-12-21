package com.rodvarled.admin.ui.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.CustomerLookup
import com.rodvarled.admin.data.remote.dto.PriceMargin
import com.rodvarled.admin.data.remote.dto.PriceRule
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.SavePriceRuleRequest
import com.rodvarled.admin.data.repository.CatalogRepository
import com.rodvarled.admin.data.repository.CustomersRepository
import com.rodvarled.admin.data.repository.PricingRepository
import com.rodvarled.admin.data.repository.StrategyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

data class PricingUiState(
    val isLoading: Boolean = true,
    val product: ProductDetail? = null,
    val rules: List<PriceRule> = emptyList(),
    val selectedVariantId: Int? = null,
    val ruleType: String = "Promotion",
    val discountType: String = "FixedPrice",
    val name: String = "",
    val valueText: String = "",
    val minimumQuantity: Int = 2,
    val customerQuery: String = "",
    val customerSuggestions: List<CustomerLookup> = emptyList(),
    val customer: CustomerLookup? = null,
    val priorityText: String = "0",
    val isSaving: Boolean = false,
    /** Cuánto margen deja la oferta que se está capturando (lo calcula el servidor); nulo mientras no hay número. */
    val margin: PriceMargin? = null,
    val error: String? = null,
    val message: String? = null
) {
    /** Precio normal de lo que se está poniendo en oferta (la medida puede tener el suyo). */
    val basePrice: Double
        get() = product?.variants?.firstOrNull { it.id == selectedVariantId }?.priceOverride ?: product?.price ?: 0.0
}

@HiltViewModel
class PricingViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val pricingRepository: PricingRepository,
    private val customersRepository: CustomersRepository,
    private val strategyRepository: StrategyRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val productId: Int = checkNotNull(savedStateHandle["id"])
    private val _uiState = MutableStateFlow(PricingUiState())
    val uiState = _uiState.asStateFlow()
    private var customerSearch: Job? = null
    private var marginJob: Job? = null

    init { load() }

    private fun load() {
        viewModelScope.launch {
            val productResult = catalogRepository.getProduct(productId)
            val rulesResult = pricingRepository.getRules(productId)
            val current = _uiState.value
            _uiState.value = current.copy(
                isLoading = false,
                product = productResult.getOrNull() ?: current.product,
                rules = rulesResult.getOrNull() ?: current.rules,
                error = productResult.exceptionOrNull()?.toUserMessage()
                    ?: rulesResult.exceptionOrNull()?.toUserMessage()
            )
        }
    }

    private fun update(change: PricingUiState.() -> PricingUiState) {
        _uiState.value = _uiState.value.change().copy(error = null, message = null)
    }

    fun onVariantChange(value: Int?) {
        update { copy(selectedVariantId = value) }
        refreshMargin()
    }

    fun onRuleTypeChange(value: String) = update { copy(ruleType = value) }

    // Cambiar la forma borra el número: 600 pesos no es 600 por ciento.
    fun onDiscountTypeChange(value: String) {
        update { if (value == discountType) this else copy(discountType = value, valueText = "", margin = null) }
        refreshMargin()
    }

    fun onNameChange(value: String) = update { copy(name = value) }

    fun onValueChange(value: String) {
        update { copy(valueText = value.filter { it.isDigit() || it == '.' }.take(10)) }
        refreshMargin()
    }

    /**
     * Le pregunta al servidor cuánto margen deja la oferta con lo capturado, con una pausa para no preguntar en cada número.
     * Solo avisa: nunca impide guardar. Si no se puede calcular, simplemente no se muestra.
     */
    private fun refreshMargin() {
        marginJob?.cancel()
        val state = _uiState.value
        val value = state.valueText.toDoubleOrNull()
        if (value == null || value < 0 || (state.discountType == "Percentage" && value > 100)) {
            _uiState.value = state.copy(margin = null)
            return
        }
        marginJob = viewModelScope.launch {
            delay(350)
            strategyRepository.previewRule(
                SavePriceRuleRequest(
                    productId = productId,
                    productBulbTypeId = state.selectedVariantId,
                    name = "Vista previa",
                    ruleType = "Promotion",
                    discountType = state.discountType,
                    value = value
                )
            ).onSuccess { _uiState.value = _uiState.value.copy(margin = it) }
                .onFailure { _uiState.value = _uiState.value.copy(margin = null) }
        }
    }
    fun onMinimumQuantityChange(value: Int) = update { copy(minimumQuantity = value.coerceIn(2, 999)) }
    fun onPriorityChange(value: String) = update { copy(priorityText = value.filter { it.isDigit() || it == '-' }.take(5)) }

    fun onCustomerQueryChange(value: String) {
        update { copy(customerQuery = value) }
        customerSearch?.cancel()
        if (value.trim().length < 2) {
            _uiState.value = _uiState.value.copy(customerSuggestions = emptyList())
            return
        }
        customerSearch = viewModelScope.launch {
            delay(300)
            customersRepository.lookup(value.trim())
                .onSuccess { _uiState.value = _uiState.value.copy(customerSuggestions = it) }
                .onFailure { _uiState.value = _uiState.value.copy(error = it.toUserMessage()) }
        }
    }

    fun onCustomerSelected(value: CustomerLookup?) {
        customerSearch?.cancel()
        update { copy(customer = value, customerQuery = "", customerSuggestions = emptyList()) }
    }

    /** Nombre que se pone solo cuando no se escribe uno. */
    private fun defaultName(state: PricingUiState): String = when (state.ruleType) {
        "Quantity" -> "Lleva ${state.minimumQuantity} o más"
        "Customer" -> "Precio para ${state.customer?.name?.trim()?.substringBefore(' ').orEmpty()}"
        else -> "Oferta de ${LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-MX"))}"
    }

    fun saveRule() {
        val state = _uiState.value
        if (state.isSaving) return
        val value = state.valueText.toDoubleOrNull()
        val problem = when {
            value == null || value < 0 || (value == 0.0 && state.discountType != "FixedPrice") -> "Pon de cuánto es la oferta."
            state.discountType == "Percentage" && value > 100 -> "El por ciento no puede pasar de 100."
            state.ruleType == "Customer" && state.customer == null -> "Elige para qué cliente es."
            else -> null
        }
        if (value == null || problem != null) {
            _uiState.value = state.copy(error = problem, message = null)
            return
        }
        _uiState.value = state.copy(isSaving = true, error = null, message = null)
        viewModelScope.launch {
            pricingRepository.createRule(
                SavePriceRuleRequest(
                    productId = productId,
                    productBulbTypeId = state.selectedVariantId,
                    customerId = if (state.ruleType == "Customer") state.customer?.id else null,
                    name = state.name.trim().ifBlank { defaultName(state) },
                    ruleType = state.ruleType,
                    discountType = state.discountType,
                    value = value,
                    minimumQuantity = if (state.ruleType == "Quantity") state.minimumQuantity else 1,
                    priority = state.priorityText.toIntOrNull() ?: 0,
                    isActive = true
                )
            ).onSuccess {
                _uiState.value = _uiState.value.copy(isSaving = false, name = "", valueText = "", customer = null, margin = null, message = "Oferta guardada.")
                load()
            }.onFailure {
                _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage())
            }
        }
    }

    /** Prende o apaga una oferta guardada, sin cambiarle nada más. */
    fun setRuleActive(rule: PriceRule, active: Boolean) {
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(isSaving = true, error = null, message = null)
        viewModelScope.launch {
            pricingRepository.updateRule(
                rule.id,
                SavePriceRuleRequest(
                    productId = rule.productId,
                    productBulbTypeId = rule.productBulbTypeId,
                    customerId = rule.customerId,
                    name = rule.name,
                    ruleType = rule.ruleType,
                    discountType = rule.discountType,
                    value = rule.value,
                    minimumQuantity = rule.minimumQuantity,
                    priority = rule.priority,
                    startsAt = rule.startsAt,
                    endsAt = rule.endsAt,
                    isActive = active
                )
            ).onSuccess {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    rules = _uiState.value.rules.map { if (it.id == rule.id) it.copy(isActive = active) else it },
                    message = if (active) "Oferta prendida." else "Oferta apagada."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage())
            }
        }
    }
}
