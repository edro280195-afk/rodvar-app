package com.rodvarled.admin.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import com.rodvarled.admin.data.repository.AppointmentsRepository
import com.rodvarled.admin.data.repository.AuthRepository
import com.rodvarled.admin.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val userName: String = "",
    val featured: FeaturedAppointment? = null,
    val otherToday: List<AppointmentSummary> = emptyList(),
    val pendingCount: Int = 0,
    val lowStockCount: Int = 0,
    val error: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val appointmentsRepository: AppointmentsRepository,
    private val catalogRepository: CatalogRepository,
    authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(userName = authRepository.userName))
    val uiState = _uiState.asStateFlow()

    private var appointments: List<AppointmentSummary> = emptyList()

    init {
        viewModelScope.launch {
            appointmentsRepository.observeAppointments()
                .combine(catalogRepository.observeLowStock()) { list, lowStock -> list to lowStock }
                .collect { (list, lowStock) ->
                    appointments = list
                    _uiState.value = _uiState.value.copy(lowStockCount = lowStock.size)
                    publishAppointments()
                }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = appointmentsRepository.refresh()
            catalogRepository.refresh()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = result.exceptionOrNull()?.let { "No se pudo actualizar. Mostrando datos guardados." }
            )
            // La hora cambió aunque los datos no: se vuelve a elegir la siguiente cita.
            publishAppointments()
        }
    }

    private fun publishAppointments() {
        val now = LocalDateTime.now()
        val today = now.toLocalDate().toString()
        val featured = pickFeaturedAppointment(appointments, now)

        _uiState.value = _uiState.value.copy(
            featured = featured,
            otherToday = appointments
                .filter { it.requestedDate == today && it.id != featured?.appointment?.id }
                .sortedBy { it.requestedTime ?: "" },
            pendingCount = appointments.count {
                it.status == "Pendiente" && (it.requestedDate == null || it.requestedDate >= today)
            }
        )
    }
}
