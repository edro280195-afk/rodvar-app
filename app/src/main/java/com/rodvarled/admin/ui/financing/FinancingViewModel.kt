package com.rodvarled.admin.ui.financing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.FinancingOverview
import com.rodvarled.admin.data.repository.FinancingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FinancingUiState(
    val isLoading: Boolean = true,
    val overview: FinancingOverview? = null,
    val error: String? = null
)

@HiltViewModel
class FinancingViewModel @Inject constructor(
    private val repository: FinancingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinancingUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    /** Si ya hay datos en pantalla se quedan mientras se actualiza (no parpadea al regresar de otra pantalla). */
    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getOverview()
                .onSuccess { _uiState.value = FinancingUiState(isLoading = false, overview = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }
}
