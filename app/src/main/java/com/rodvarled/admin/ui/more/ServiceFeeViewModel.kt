package com.rodvarled.admin.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.DEFAULT_HOME_VISIT_FEE
import com.rodvarled.admin.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServiceFeeUiState(
    val isLoading: Boolean = true,
    /** Ya se sabe cuál es la tarifa vigente. Sin esto no se deja guardar, para no pisarla con la de fábrica. */
    val isLoaded: Boolean = false,
    /** Tarifa vigente de la revisión a domicilio (la que ya se publica). */
    val fee: Double = DEFAULT_HOME_VISIT_FEE,
    /** Lo que se está escribiendo. */
    val draft: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
) {
    val draftValue: Double? get() = draft.toDoubleOrNull()?.takeIf { it in 0.0..MAX_HOME_VISIT_FEE }
}

/** Tope que acepta el servidor. */
const val MAX_HOME_VISIT_FEE = 100_000.0

@HiltViewModel
class ServiceFeeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServiceFeeUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = !_uiState.value.isLoaded, error = null)
            settingsRepository.getServiceFees()
                .onSuccess {
                    val state = _uiState.value
                    // No se borra lo que ya se esté escribiendo.
                    val untouched = !state.isLoaded || state.draftValue == state.fee
                    _uiState.value = state.copy(
                        isLoading = false,
                        isLoaded = true,
                        fee = it.homeVisitFee,
                        draft = if (untouched) ChargeMath.formatInput(it.homeVisitFee) else state.draft
                    )
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun onDraftChange(value: String) {
        _uiState.value = _uiState.value.copy(draft = value, saved = false, error = null)
    }

    /** Sube o baja la tarifa de 50 en 50. */
    fun step(delta: Int) {
        val next = ((_uiState.value.draftValue ?: 0.0) + delta).coerceIn(0.0, MAX_HOME_VISIT_FEE)
        onDraftChange(ChargeMath.formatInput(next))
    }

    fun save() {
        val state = _uiState.value
        val value = state.draftValue ?: return
        if (!state.isLoaded || state.isSaving) return
        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            settingsRepository.updateHomeVisitFee(value)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        saved = true,
                        fee = it.homeVisitFee,
                        draft = ChargeMath.formatInput(it.homeVisitFee)
                    )
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }
}
