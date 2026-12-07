package com.rodvarled.admin.ui.components

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val longDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "MX"))

/** Fecha del servidor como día local. Las fechas con hora vienen en horario universal. */
fun parseServerDay(value: String?, zone: ZoneId = ZoneId.systemDefault()): LocalDate? {
    if (value.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(value).atZoneSameInstant(zone).toLocalDate() }
        .recoverCatching { LocalDateTime.parse(value).atOffset(ZoneOffset.UTC).atZoneSameInstant(zone).toLocalDate() }
        .recoverCatching { LocalDate.parse(value) }
        .getOrNull()
}

/** "7 dic 2027". */
fun formatLongDate(value: String?): String = parseServerDay(value)?.format(longDate) ?: "Sin fecha"
