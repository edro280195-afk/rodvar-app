package com.rodvarled.admin.ui.strategy

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.CommercialRole
import com.rodvarled.admin.data.remote.dto.SaveProductStrategyRequest
import com.rodvarled.admin.data.remote.dto.StrategyProduct
import com.rodvarled.admin.data.repository.StrategyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StrategyDetailUiState(
    val isLoading: Boolean = true,
    val product: StrategyProduct? = null,
    /** Lo que se está editando; se llena al cargar el producto. */
    val role: String? = null,
    val minText: String = "",
    val targetText: String = "",
    val notes: String = "",
    val isSaving: Boolean = false,
    val message: String? = null,
    val error: String? = null
) {
    /** Hay cambios sin guardar respecto a lo que tiene el producto. */
    val isDirty: Boolean
        get() {
            val p = product ?: return false
            return role != p.role ||
                minText != (if (p.hasOwnMin) percentInput(p.minMarginPercent) else "") ||
                targetText != (if (p.hasOwnTarget) percentInput(p.targetMarginPercent) else "") ||
                notes.trim() != p.notes.orEmpty().trim()
        }
}

@HiltViewModel
class StrategyDetailViewModel @Inject constructor(
    private val repository: StrategyRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val productId: Int = checkNotNull(savedStateHandle["id"])
    private val _uiState = MutableStateFlow(StrategyDetailUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getProduct(productId)
                .onSuccess { _uiState.value = _uiState.value.fillFrom(it).copy(isLoading = false) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    private fun StrategyDetailUiState.fillFrom(product: StrategyProduct) = copy(
        product = product,
        role = product.role,
        minText = if (product.hasOwnMin) percentInput(product.minMarginPercent) else "",
        targetText = if (product.hasOwnTarget) percentInput(product.targetMarginPercent) else "",
        notes = product.notes.orEmpty()
    )

    private fun edit(change: StrategyDetailUiState.() -> StrategyDetailUiState) {
        _uiState.value = _uiState.value.change().copy(message = null, error = null)
    }

    /** Tocar el papel que ya tiene lo quita. */
    fun onRoleChange(value: String) = edit { copy(role = if (role == value) null else value.takeIf { it in CommercialRole.all }) }
    fun onMinChange(value: String) = edit { copy(minText = value.filter { it.isDigit() || it == '.' }.take(5)) }
    fun onTargetChange(value: String) = edit { copy(targetText = value.filter { it.isDigit() || it == '.' }.take(5)) }
    fun onNotesChange(value: String) = edit { copy(notes = value.take(1000)) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.product == null) return
        val min = parsePercentInput(state.minText)
        val target = parsePercentInput(state.targetText)
        val problem = when {
            min != null && (min.isNaN() || min < 0.0 || min > 99.9) -> "El margen mínimo va de 0 a 99.9 %."
            target != null && (target.isNaN() || target < 0.0 || target > 99.9) -> "El margen objetivo va de 0 a 99.9 %."
            min != null && target != null && min > target -> "El mínimo no puede ser mayor que el objetivo."
            else -> null
        }
        if (problem != null) {
            _uiState.value = state.copy(error = problem, message = null)
            return
        }
        _uiState.value = state.copy(isSaving = true, error = null, message = null)
        viewModelScope.launch {
            repository.saveProduct(
                productId,
                SaveProductStrategyRequest(
                    role = state.role,
                    minMarginPercent = min,
                    targetMarginPercent = target,
                    notes = state.notes.trim().ifBlank { null }
                )
            ).onSuccess {
                _uiState.value = _uiState.value.copy(isSaving = false, message = "Guardado.")
                load()
            }.onFailure {
                _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage())
            }
        }
    }
}
