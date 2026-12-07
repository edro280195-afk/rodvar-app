package com.rodvarled.admin.ui.appointments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import com.rodvarled.admin.data.repository.AppointmentsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

val APPOINTMENT_FILTERS = listOf("Todas", "Pendiente", "Confirmada", "Instalada", "Cancelada")

data class AppointmentsListUiState(
    val isLoading: Boolean = true,
    val allAppointments: List<AppointmentSummary> = emptyList(),
    val filtered: List<AppointmentSummary> = emptyList(),
    val filter: String = "Todas",
    /** Día que se está viendo; null muestra todas las fechas. */
    val selectedDate: String? = LocalDate.now().toString(),
    val searching: Boolean = false,
    val query: String = "",
    val error: String? = null
)

@HiltViewModel
class AppointmentsListViewModel @Inject constructor(
    private val repository: AppointmentsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentsListUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAppointments().collect { appointments ->
                change { it.copy(allAppointments = appointments) }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.refresh()
                .onFailure { error -> _uiState.update { it.copy(error = error.toUserMessage()) } }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onFilterChange(filter: String) = change { it.copy(filter = filter) }

    fun onQueryChange(query: String) = change { it.copy(query = query) }

    fun onDateChange(date: String?) = change { it.copy(selectedDate = date) }

    fun openSearch() = change { it.copy(searching = true) }

    fun closeSearch() = change { it.copy(searching = false, query = "", filter = "Todas") }

    /** Muestra las citas sin confirmar de cualquier fecha. */
    fun showPending() = change { it.copy(searching = true, query = "", filter = "Pendiente") }

    private fun change(transform: (AppointmentsListUiState) -> AppointmentsListUiState) {
        _uiState.update { current ->
            val next = transform(current)
            next.copy(
                filtered = filterAgenda(next.allAppointments, next.selectedDate, next.searching, next.filter, next.query)
            )
        }
    }
}
