package com.rodvarled.admin.ui.financing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.FinancingDetail
import com.rodvarled.admin.data.remote.dto.FinancingPreview
import com.rodvarled.admin.data.remote.dto.SaveFinancingRequest
import com.rodvarled.admin.data.repository.FinancingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FinancingPlanUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    /** Lo que se pagó por la compra: el plan reparte esto (más el interés). */
    val totalPaid: Double = 0.0,
    /** La compra ya tiene plan: se está cambiando, no creando. */
    val hasPlan: Boolean = false,
    val existingMonths: Int = 0,
    val paidCount: Int = 0,
    val months: Int = DEFAULT_MONTHS,
    val interest: Double = 0.0,
    val firstDue: String? = null,
    val notes: String = "",
    /** Con plan existente: volver a repartir las mensualidades aunque el plazo siga igual. */
    val regenerate: Boolean = false,
    val preview: FinancingPreview? = null,
    val previewError: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
) {
    /** Si cambia el plazo, o el plan es nuevo, las mensualidades se reparten otra vez sí o sí. */
    val effectiveRegenerate: Boolean get() = !hasPlan || regenerate || months != existingMonths

    companion object {
        const val DEFAULT_MONTHS = 6
        const val MAX_MONTHS = 60
    }
}

@HiltViewModel
class FinancingPlanViewModel @Inject constructor(
    private val repository: FinancingRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val purchaseId: Int = savedStateHandle.get<Int>("id") ?: 0

    private val _uiState = MutableStateFlow(FinancingPlanUiState())
    val uiState = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getPurchase(purchaseId)
                .onSuccess { fill(it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    private fun fill(detail: FinancingDetail) {
        val plan = detail.plan
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            title = detail.summary.title,
            totalPaid = detail.totalPaidMxn,
            hasPlan = plan != null,
            existingMonths = plan?.months ?: 0,
            paidCount = plan?.installmentsPaid ?: 0,
            months = plan?.months ?: FinancingPlanUiState.DEFAULT_MONTHS,
            interest = plan?.interestMxn ?: 0.0,
            firstDue = plan?.firstDueDate,
            notes = plan?.notes.orEmpty()
        )
        schedulePreview()
    }

    private fun edit(change: FinancingPlanUiState.() -> FinancingPlanUiState) {
        _uiState.value = _uiState.value.change().copy(error = null)
        schedulePreview()
    }

    fun onMonthsChange(value: Int) = edit { copy(months = value.coerceIn(1, FinancingPlanUiState.MAX_MONTHS)) }
    fun onInterestChange(value: Double) = edit { copy(interest = value.coerceAtLeast(0.0)) }
    fun onFirstDueChange(value: String?) = edit { copy(firstDue = value) }
    fun onNotesChange(value: String) = edit { copy(notes = value.take(500)) }
    fun onRegenerateChange(value: Boolean) = edit { copy(regenerate = value) }

    private fun request(state: FinancingPlanUiState) = SaveFinancingRequest(
        months = state.months,
        firstDueDate = state.firstDue,
        interestMxn = state.interest,
        notes = state.notes.trim().ifBlank { null },
        regenerate = state.effectiveRegenerate
    )

    /** Pide al servidor cómo quedarían las mensualidades (con una pausa para no preguntar en cada toque). */
    private fun schedulePreview() {
        previewJob?.cancel()
        val state = _uiState.value
        if (state.isLoading || state.totalPaid <= 0.0) return
        previewJob = viewModelScope.launch {
            delay(350)
            repository.preview(purchaseId, request(state))
                .onSuccess { _uiState.value = _uiState.value.copy(preview = it, previewError = null) }
                .onFailure { _uiState.value = _uiState.value.copy(preview = null, previewError = it.toUserMessage()) }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.totalPaid <= 0.0) {
            _uiState.value = state.copy(error = "La compra no tiene un total pagado: captúralo primero en la compra.")
            return
        }
        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            repository.savePlan(purchaseId, request(state))
                .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, saved = true) }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }
}
