package com.rodvarled.admin.ui.charge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.pricing.ChargeLine
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.ComboChoice
import com.rodvarled.admin.data.remote.dto.ExpandComboRequest
import com.rodvarled.admin.data.remote.dto.ExpandedCombo
import com.rodvarled.admin.data.repository.StrategyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ComboPickerUiState(
    val isLoading: Boolean = true,
    /** Solo los combos que se ofrecen hoy. */
    val combos: List<Combo> = emptyList(),
    /** Combo al que se le están escogiendo las medidas que faltan. */
    val selected: Combo? = null,
    /** Medida elegida para cada parte sin medida: id de la parte → id de la medida. */
    val choices: Map<Int, Int> = emptyMap(),
    val isAdding: Boolean = false,
    val error: String? = null
) {
    /** Faltan medidas por escoger en el combo abierto. */
    val missingChoices: Boolean
        get() = selected?.items?.any { it.productBulbTypeId == null && it.id !in choices } == true
}

/** Elige un combo para el cobro: el servidor reparte su precio entre las piezas y la app agrega los renglones. */
@HiltViewModel
class ComboPickerViewModel @Inject constructor(
    private val repository: StrategyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ComboPickerUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getCurrentCombos()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, combos = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    /** Si el combo ya trae todas sus medidas se agrega de inmediato; si no, se piden primero. */
    fun onComboTapped(combo: Combo, onLines: (List<ChargeLine>) -> Unit) {
        if (combo.needsVariantChoice) {
            _uiState.value = _uiState.value.copy(selected = combo, choices = emptyMap(), error = null)
        } else {
            add(combo, emptyMap(), onLines)
        }
    }

    fun onChoice(comboItemId: Int, variantId: Int) {
        _uiState.value = _uiState.value.copy(choices = _uiState.value.choices + (comboItemId to variantId), error = null)
    }

    fun backToList() {
        _uiState.value = _uiState.value.copy(selected = null, choices = emptyMap(), error = null)
    }

    fun confirmChoices(onLines: (List<ChargeLine>) -> Unit) {
        val state = _uiState.value
        val combo = state.selected ?: return
        if (state.missingChoices) {
            _uiState.value = state.copy(error = "Escoge la medida de cada foco del combo.")
            return
        }
        add(combo, state.choices, onLines)
    }

    private fun add(combo: Combo, choices: Map<Int, Int>, onLines: (List<ChargeLine>) -> Unit) {
        if (_uiState.value.isAdding) return
        _uiState.value = _uiState.value.copy(isAdding = true, error = null)
        viewModelScope.launch {
            repository.expandCombo(
                combo.id,
                ExpandComboRequest(choices = choices.map { (itemId, variantId) -> ComboChoice(itemId, variantId) })
            ).onSuccess { expanded ->
                _uiState.value = _uiState.value.copy(isAdding = false, selected = null, choices = emptyMap())
                onLines(expanded.toChargeLines())
            }.onFailure {
                _uiState.value = _uiState.value.copy(isAdding = false, error = it.toUserMessage())
            }
        }
    }
}

/** Los renglones del combo ya con el precio repartido; quedan marcados con el combo del que vienen. */
fun ExpandedCombo.toChargeLines(): List<ChargeLine> = lines.map { line ->
    ChargeLine(
        key = UUID.randomUUID().toString(),
        productId = line.productId,
        variantId = line.productBulbTypeId,
        name = line.productName,
        variantName = line.variantName?.takeIf { it.isNotBlank() },
        quantity = line.quantity,
        listUnitPrice = line.listUnitPrice,
        unitPrice = line.unitPrice,
        comboId = comboId,
        comboName = name
    )
}
