package com.rodvarled.admin.ui.dashboard

import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** La cita que se muestra en grande en Inicio. [isOverdue] = ya pasó su hora y sigue sin cerrarse. */
data class FeaturedAppointment(
    val appointment: AppointmentSummary,
    val isOverdue: Boolean
)

// Una cita sigue contando como "la siguiente" hasta dos horas después de su hora.
private const val GRACE_HOURS = 2L

fun pickFeaturedAppointment(appointments: List<AppointmentSummary>, now: LocalDateTime): FeaturedAppointment? {
    val today = now.toLocalDate()

    val open = appointments
        .filter { it.status == "Pendiente" || it.status == "Confirmada" }
        .mapNotNull { appointment ->
            val date = runCatching { LocalDate.parse(appointment.requestedDate) }.getOrNull() ?: return@mapNotNull null
            val time = runCatching { LocalTime.parse(appointment.requestedTime) }.getOrNull()
            Triple(appointment, date, time)
        }
        .filter { (_, date, _) -> !date.isBefore(today) }
        .sortedWith(compareBy({ it.second }, { it.third ?: LocalTime.MAX }))

    val upcoming = open.firstOrNull { (_, date, time) ->
        date.isAfter(today) || time == null || LocalDateTime.of(date, time).isAfter(now.minusHours(GRACE_HOURS))
    }
    if (upcoming != null) return FeaturedAppointment(upcoming.first, isOverdue = false)

    // Ya no queda nada por delante: se recuerda la última de hoy que quedó abierta.
    return open.lastOrNull()?.let { FeaturedAppointment(it.first, isOverdue = true) }
}
