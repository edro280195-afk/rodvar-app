package com.rodvarled.admin.ui.combos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.ComboSuggestion
import com.rodvarled.admin.data.repository.StrategyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CombosUiState(
    val isLoading: Boolean = true,
    val combos: List<Combo> = emptyList(),
    /** Lo que ya vendes junto seguido y todavía no es combo. */
    val suggestions: List<ComboSuggestion> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class CombosViewModel @Inject constructor(
    private val repository: StrategyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CombosUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val combos = repository.getCombos()
            // Las sugerencias son un extra: si fallan no se bloquea la lista de combos.
            val suggestions = repository.getSuggestions()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                combos = combos.getOrNull() ?: _uiState.value.combos,
                suggestions = suggestions.getOrNull() ?: emptyList(),
                error = combos.exceptionOrNull()?.toUserMessage()
            )
        }
    }

    fun dismissError() { _uiState.value = _uiState.value.copy(error = null) }
}
