package com.rodvarled.admin.ui.strategy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.SaveStrategySettingsRequest
import com.rodvarled.admin.data.remote.dto.StrategyOverview
import com.rodvarled.admin.data.remote.dto.StrategyProduct
import com.rodvarled.admin.data.repository.StrategyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StrategyUiState(
    val isLoading: Boolean = true,
    val overview: StrategyOverview? = null,
    /** Solo los productos que tienen algún aviso. */
    val onlyAlerts: Boolean = false,
    val editingSettings: Boolean = false,
    val minText: String = "",
    val targetText: String = "",
    val isSaving: Boolean = false,
    val message: String? = null,
    val error: String? = null
) {
    /** Productos en el orden que conviene verlos: primero los de avisos más graves. */
    val products: List<StrategyProduct>
        get() {
            val all = overview?.products.orEmpty()
            val filtered = if (onlyAlerts) all.filter { it.alerts.isNotEmpty() } else all
            return filtered.sortedWith(
                compareBy<StrategyProduct> { !it.isActive }
                    .thenBy { severityRank(it.topSeverity) }
                    .thenBy { it.productName.lowercase() }
            )
        }
}

@HiltViewModel
class StrategyViewModel @Inject constructor(
    private val repository: StrategyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StrategyUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getOverview()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, overview = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun toggleOnlyAlerts(value: Boolean) { _uiState.value = _uiState.value.copy(onlyAlerts = value) }

    fun dismissMessage() { _uiState.value = _uiState.value.copy(message = null, error = null) }

    fun openSettings() {
        val settings = _uiState.value.overview?.settings ?: return
        _uiState.value = _uiState.value.copy(
            editingSettings = true,
            minText = percentInput(settings.minMarginPercent),
            targetText = percentInput(settings.targetMarginPercent),
            error = null
        )
    }

    fun closeSettings() { _uiState.value = _uiState.value.copy(editingSettings = false, error = null) }

    fun onMinChange(value: String) { _uiState.value = _uiState.value.copy(minText = value.filter { it.isDigit() || it == '.' }.take(5), error = null) }
    fun onTargetChange(value: String) { _uiState.value = _uiState.value.copy(targetText = value.filter { it.isDigit() || it == '.' }.take(5), error = null) }

    fun saveSettings() {
        val state = _uiState.value
        if (state.isSaving) return
        val min = state.minText.toDoubleOrNull()
        val target = state.targetText.toDoubleOrNull()
        val problem = when {
            min == null || target == null -> "Escribe los dos márgenes."
            min < 0.0 || target < 0.0 || min > 99.9 || target > 99.9 -> "Los márgenes van de 0 a 99.9 %."
            min > target -> "El mínimo no puede ser mayor que el objetivo."
            else -> null
        }
        if (min == null || target == null || problem != null) {
            _uiState.value = state.copy(error = problem)
            return
        }
        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            repository.saveSettings(SaveStrategySettingsRequest(min, target))
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, editingSettings = false, message = "Márgenes guardados.")
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }
}
