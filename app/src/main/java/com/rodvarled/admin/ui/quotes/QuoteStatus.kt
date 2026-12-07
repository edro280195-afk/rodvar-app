package com.rodvarled.admin.ui.quotes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.ui.graphics.vector.ImageVector
import com.rodvarled.admin.ui.components.Tone

/** En qué va una cotización, dicho como se habla. */
enum class QuoteStatus(
    /** Palabra corta para la lista. */
    val word: String,
    /** Filtro que la agrupa. */
    val filterLabel: String,
    /** Frase grande de la ficha. */
    val headline: String,
    val tone: Tone,
    val icon: ImageVector
) {
    Draft("Sin mandar", "Sin mandar", "Todavía no se la mandas", Tone.Gray, Icons.Filled.Edit),
    Waiting("Esperando", "Esperando", "Esperando que conteste", Tone.Amber, Icons.Filled.Schedule),
    Accepted("Aceptada", "Aceptadas", "Sí la aceptó", Tone.Green, Icons.Filled.Check),
    Rejected("No quiso", "No quisieron", "No la quiso", Tone.Red, Icons.Filled.Close),
    Booked("Con cita", "Con cita", "Ya tiene cita", Tone.Blue, Icons.Filled.Event),
    Installed("Instalada", "Instaladas", "Ya se instaló", Tone.Green, Icons.Filled.Build),
    Cancelled("Cancelada", "Canceladas", "Cancelada", Tone.Gray, Icons.Filled.Block)
}

fun quoteStatus(raw: String): QuoteStatus = when (raw) {
    "Draft", "Borrador de Cita" -> QuoteStatus.Draft
    "Aprobada" -> QuoteStatus.Accepted
    "Rechazada" -> QuoteStatus.Rejected
    "Agendado" -> QuoteStatus.Booked
    "Instalado" -> QuoteStatus.Installed
    "Cancelado" -> QuoteStatus.Cancelled
    // El servidor manda "Pendiente" cuando la cotización no trae estado.
    else -> QuoteStatus.Waiting
}

/** Solo se manda el enlace mientras el cliente todavía puede decir que sí. */
fun canShareQuote(raw: String): Boolean =
    quoteStatus(raw) in setOf(QuoteStatus.Draft, QuoteStatus.Waiting, QuoteStatus.Rejected)
