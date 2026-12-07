package com.rodvarled.admin.ui.appointments

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rodvarled.admin.core.util.PhoneUtils
import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val localeMx = Locale("es", "MX")

fun formatAppointmentDate(dateStr: String?): String {
    if (dateStr.isNullOrBlank()) return "Sin fecha"
    return runCatching {
        val date = LocalDate.parse(dateStr)
        val dayName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, localeMx).replaceFirstChar { it.uppercase() }
        "$dayName ${date.format(DateTimeFormatter.ofPattern("d MMM", localeMx))}"
    }.getOrDefault(dateStr)
}

fun formatAppointmentTime(timeStr: String?): String? {
    if (timeStr.isNullOrBlank()) return null
    return runCatching { LocalTime.parse(timeStr).format(DateTimeFormatter.ofPattern("h:mm a", localeMx)) }
        .getOrDefault(timeStr)
}

fun dateGroupLabel(dateStr: String?, today: LocalDate = LocalDate.now()): String {
    val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return "Sin fecha"
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)
    return when {
        days == 0L -> "Hoy"
        days == 1L -> "Mañana"
        days == -1L -> "Ayer"
        days in 2..6 -> date.dayOfWeek.getDisplayName(TextStyle.FULL, localeMx).replaceFirstChar { it.uppercase() }
        else -> date.format(DateTimeFormatter.ofPattern("d 'de' MMMM", localeMx))
    }
}

/** Hora dicha como se dice: "10:00 de la mañana". */
fun spokenTime(timeStr: String?): String? {
    val time = runCatching { LocalTime.parse(timeStr) }.getOrNull() ?: return null
    val period = when {
        time.hour < 12 -> "de la mañana"
        time.hour == 12 -> "del día"
        time.hour < 19 -> "de la tarde"
        else -> "de la noche"
    }
    return "${clockText(time)} $period"
}

/** "1:00" a partir de las 13:00. */
fun clockText(time: LocalTime): String = "%d:%02d".format((time.hour + 11) % 12 + 1, time.minute)

fun appointmentStatusLabel(status: String): String = if (status == "Pendiente") "Sin confirmar" else status

fun appointmentStatusTone(status: String): Tone = when (status) {
    "Pendiente" -> Tone.Amber
    "Confirmada" -> Tone.Blue
    "Instalada" -> Tone.Green
    "Cancelada" -> Tone.Red
    else -> Tone.Gray
}

private fun appointmentStatusIcon(status: String): ImageVector = when (status) {
    "Pendiente" -> Icons.Outlined.Schedule
    "Instalada" -> Icons.Outlined.VerifiedUser
    "Cancelada" -> Icons.Outlined.Close
    else -> Icons.Outlined.Check
}

/** El vehículo de la cita, o null si no se capturó. */
fun AppointmentSummary.vehicleLabel(): String? = vehicleInfo.takeIf { it.isNotBlank() && it != "No especificado" }

val AppointmentSummary.isAtHome: Boolean
    get() = !serviceAddress.isNullOrBlank() || (serviceLatitude != null && serviceLongitude != null)

val AppointmentSummary.hasPhone: Boolean
    get() = customerPhone.isNotBlank() && customerPhone != "N/A"

fun Context.openWhatsApp(phone: String, message: String? = null) {
    val url = if (message == null) PhoneUtils.buildWhatsAppUrl(phone) else PhoneUtils.buildWhatsAppUrl(phone, message)
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

fun Context.dialPhone(phone: String) {
    val clean = phone.replace(Regex("[^0-9+]"), "")
    runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))) }
}

/** Mensaje de WhatsApp con el enlace para que el cliente confirme su cita. */
fun buildConfirmationMessage(customerName: String, requestedDate: String?, requestedTime: String?, portalUrl: String): String {
    val firstName = customerName.trim()
        .substringBefore(' ')
        .lowercase()
        .replaceFirstChar { it.titlecase() }
        .ifBlank { "cliente" }
    val date = requestedDate
        ?.takeIf { it.isNotBlank() }
        ?.let(::formatAppointmentDate)
    val time = formatAppointmentTime(requestedTime)
    val schedule = when {
        date != null && time != null -> " el $date a las $time"
        date != null -> " el $date"
        time != null -> " a las $time"
        else -> ""
    }

    return "Hola, $firstName. Confirma tu cita Rodvar LED$schedule en este enlace:\n$portalUrl\nToca «Confirmar cita»."
}

/** Tarjeta de una cita: la hora en grande, quién es, en qué va y WhatsApp a un toque. */
@Composable
fun AppointmentCard(
    appointment: AppointmentSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val time = runCatching { LocalTime.parse(appointment.requestedTime) }.getOrNull()
    val detail = listOfNotNull(
        if (appointment.isRevision) "Solo revisión" else appointment.vehicleLabel(),
        if (appointment.isAtHome) "A domicilio" else "Taller"
    ).joinToString(" · ")
    val resources = listOfNotNull(
        appointment.technicianName?.takeIf { it.isNotBlank() }?.let { "Téc. $it" },
        appointment.serviceBayName?.takeIf { it.isNotBlank() }?.let { "Bahía $it" }
    ).joinToString(" · ")

    Surface(shape = RoundedCornerShape(28.dp), color = RodvarSurface, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClickLabel = "Ver la cita", onClick = onClick)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .width(72.dp)
                        .heightIn(min = 82.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(RodvarNight)
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        time?.let(::clockText) ?: "—",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        if (time == null) "sin hora" else if (time.hour < 12) "a.m." else "p.m.",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = RodvarLed
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        appointment.customerName,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
                        color = RodvarTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = RodvarTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (resources.isNotBlank()) {
                        Text(
                            resources,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Pill(
                        appointmentStatusLabel(appointment.status),
                        tone = appointmentStatusTone(appointment.status),
                        icon = appointmentStatusIcon(appointment.status)
                    )
                }
            }

            if (appointment.hasPhone) {
                Surface(
                    onClick = { context.openWhatsApp(appointment.customerPhone) },
                    shape = RoundedCornerShape(18.dp),
                    color = Tone.Green.container,
                    contentColor = Tone.Green.content,
                    modifier = Modifier.padding(start = 8.dp).size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "WhatsApp a ${appointment.customerName}")
                    }
                }
            }
        }
    }
}
