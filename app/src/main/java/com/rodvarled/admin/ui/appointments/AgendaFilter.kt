package com.rodvarled.admin.ui.appointments

import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import java.time.LocalDate

/**
 * Qué citas se ven en la agenda y en qué orden.
 *
 * - Viendo un día: las de ese día, de la más temprana a la más tarde; las canceladas al final.
 * - Buscando o viendo "Todas": primero las que no tienen fecha, luego las que vienen y al final las pasadas.
 */
fun filterAgenda(
    appointments: List<AppointmentSummary>,
    selectedDate: String?,
    searching: Boolean,
    status: String,
    query: String,
    today: LocalDate = LocalDate.now()
): List<AppointmentSummary> {
    if (!searching && selectedDate != null) {
        return appointments
            .filter { it.requestedDate == selectedDate }
            .sortedWith(compareBy<AppointmentSummary> { it.status == "Cancelada" }.thenBy { it.requestedTime ?: "99" })
    }

    val q = query.trim().lowercase()
    val matches = appointments.filter { appointment ->
        (!searching || status == "Todas" || appointment.status == status) &&
            (!searching || q.isEmpty() ||
                appointment.customerName.lowercase().contains(q) ||
                appointment.customerPhone.contains(q) ||
                appointment.technicianName?.lowercase()?.contains(q) == true ||
                appointment.serviceBayName?.lowercase()?.contains(q) == true)
    }

    val todayText = today.toString()
    val undated = matches.filter { it.requestedDate.isNullOrBlank() }
    val upcoming = matches
        .filter { !it.requestedDate.isNullOrBlank() && it.requestedDate!! >= todayText }
        .sortedWith(compareBy<AppointmentSummary> { it.requestedDate }.thenBy { it.requestedTime ?: "99" })
    val past = matches
        .filter { !it.requestedDate.isNullOrBlank() && it.requestedDate!! < todayText }
        .sortedWith(compareByDescending<AppointmentSummary> { it.requestedDate }.thenBy { it.requestedTime ?: "99" })
    return undated + upcoming + past
}

/** Citas sin confirmar (sin fecha o de hoy en adelante) que no están en el día que se está viendo. */
fun pendingElsewhere(appointments: List<AppointmentSummary>, selectedDate: String?, today: LocalDate = LocalDate.now()): Int {
    if (selectedDate == null) return 0
    val todayText = today.toString()
    return appointments.count {
        it.status == "Pendiente" && it.requestedDate != selectedDate &&
            (it.requestedDate.isNullOrBlank() || it.requestedDate!! >= todayText)
    }
}
