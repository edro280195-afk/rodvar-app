package com.rodvarled.admin.ui.appointments

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.PhoneUtils
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import com.rodvarled.admin.data.repository.AppointmentsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppointmentDetailUiState(
    val isLoading: Boolean = true,
    val appointment: AppointmentSummary? = null,
    val error: String? = null,
    val actionInProgress: Boolean = false,
    val whatsAppUrlToOpen: String? = null,
    val snackbarMessage: String? = null
)

@HiltViewModel
class AppointmentDetailViewModel @Inject constructor(
    private val repository: AppointmentsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val appointmentId: Int = checkNotNull(savedStateHandle["id"])

    private val _uiState = MutableStateFlow(AppointmentDetailUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    /** Vuelve a pedir la cita sin mostrar el cargando (al regresar de otra pantalla). */
    fun reload() {
        if (_uiState.value.isLoading || _uiState.value.actionInProgress) return
        viewModelScope.launch {
            repository.getAppointment(appointmentId)
                .onSuccess { _uiState.value = _uiState.value.copy(appointment = it, error = null) }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getAppointment(appointmentId)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, appointment = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun confirm() = updateStatus("Confirmada")

    fun cancel(reason: String?) = updateStatus("Cancelada", reason)

    fun reserveStock() {
        if (_uiState.value.actionInProgress) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(actionInProgress = true)
            repository.reserveStock(appointmentId)
                .onSuccess { appointment ->
                    _uiState.value = _uiState.value.copy(
                        actionInProgress = false,
                        appointment = appointment,
                        snackbarMessage = when (appointment.stockReservationStatus) {
                            "Completa" -> "Inventario apartado para toda la cita."
                            "Parcial" -> "Se apartó una parte; falta inventario para el resto."
                            else -> "No hay existencias disponibles para apartar."
                        }
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage())
                }
        }
    }

    private fun updateStatus(status: String, reason: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(actionInProgress = true)
            repository.updateStatus(appointmentId, status, reason)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, appointment = it, snackbarMessage = "Cita actualizada a $status")
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage())
                }
        }
    }

    fun sendItinerary() {
        val appointment = _uiState.value.appointment ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(actionInProgress = true)
            repository.sendItinerary(appointmentId)
                .onSuccess {
                    val message = buildConfirmationMessage(
                        appointment.customerName, appointment.requestedDate, appointment.requestedTime, it.portalUrl
                    )
                    val whatsAppUrl = PhoneUtils.buildWhatsAppUrl(appointment.customerPhone, message)
                    _uiState.value = _uiState.value.copy(actionInProgress = false, whatsAppUrlToOpen = whatsAppUrl)
                    reload()
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(actionInProgress = false, snackbarMessage = it.toUserMessage())
                }
        }
    }

    fun consumeWhatsAppUrl() {
        _uiState.value = _uiState.value.copy(whatsAppUrlToOpen = null)
    }

    fun consumeSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }
}
