package com.rodvarled.admin.ui.indicators

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.Indicators
import com.rodvarled.admin.data.repository.ReplenishmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Periodos que se pueden comparar contra los mismos días de antes. */
val IndicatorWindows = listOf(7, 30, 90)

data class IndicatorsUiState(
    val isLoading: Boolean = true,
    val windowDays: Int = 30,
    val indicators: Indicators? = null,
    val error: String? = null
)

@HiltViewModel
class IndicatorsViewModel @Inject constructor(
    private val repository: ReplenishmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(IndicatorsUiState())
    val uiState = _uiState.asStateFlow()

    /** La pantalla lo pide cada vez que se abre o se regresa a ella. Si ya hay datos se quedan mientras se actualiza. */
    fun load() {
        val days = _uiState.value.windowDays
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getIndicators(days)
                .onSuccess { result ->
                    // Si el dueño cambió de periodo mientras tanto, esta respuesta ya no es la que pidió.
                    if (_uiState.value.windowDays == days) {
                        _uiState.value = _uiState.value.copy(isLoading = false, indicators = result)
                    }
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun setWindow(days: Int) {
        if (_uiState.value.windowDays == days) return
        _uiState.value = _uiState.value.copy(windowDays = days)
        load()
    }
}
