package com.rodvarled.admin.ui.strategy

import com.rodvarled.admin.data.remote.dto.AlertSeverity
import com.rodvarled.admin.data.remote.dto.CommercialRole
import com.rodvarled.admin.data.remote.dto.MarginStatus
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.costing.formatPercent

/** Color según cómo queda el margen: verde bien, azul falta para el objetivo, ámbar bajo tu mínimo, rojo pierdes dinero. */
fun marginTone(status: String): Tone = when (status) {
    MarginStatus.GOOD -> Tone.Green
    MarginStatus.BELOW_TARGET -> Tone.Blue
    MarginStatus.BELOW_FLOOR -> Tone.Amber
    MarginStatus.BELOW_COST -> Tone.Red
    else -> Tone.Gray
}

/** Lo que va dentro de la pastilla del margen. */
fun marginPillText(status: String, percent: Double?): String = when (status) {
    MarginStatus.NO_COST -> "Sin costo"
    MarginStatus.BELOW_COST -> "Bajo el costo"
    else -> formatPercent(percent)
}

/** Explicación corta del estado, en palabras del dueño. */
fun marginStatusText(status: String): String = when (status) {
    MarginStatus.GOOD -> "En tu objetivo"
    MarginStatus.BELOW_TARGET -> "Cumple tu mínimo, falta para tu objetivo"
    MarginStatus.BELOW_FLOOR -> "Debajo de tu mínimo"
    MarginStatus.BELOW_COST -> "Cuesta más de lo que cobras"
    else -> "Falta el costo para calcular"
}

fun severityTone(severity: String?): Tone = when (severity) {
    AlertSeverity.HIGH -> Tone.Red
    AlertSeverity.MEDIUM -> Tone.Amber
    AlertSeverity.INFO -> Tone.Blue
    else -> Tone.Gray
}

/** Para ordenar: lo más grave primero. */
fun severityRank(severity: String?): Int = when (severity) {
    AlertSeverity.HIGH -> 0
    AlertSeverity.MEDIUM -> 1
    AlertSeverity.INFO -> 2
    else -> 3
}

fun severityLabel(severity: String?): String = when (severity) {
    AlertSeverity.HIGH -> "Urgente"
    AlertSeverity.MEDIUM -> "Revisa"
    AlertSeverity.INFO -> "Aviso"
    else -> ""
}

/** Qué quiere decir cada papel comercial; es una nota tuya, no cambia ningún precio. */
fun roleHint(role: String): String = when (role) {
    CommercialRole.ENTRY -> "El que atrae al cliente"
    CommercialRole.MAIN -> "El que más vendes"
    CommercialRole.PREMIUM -> "El de mejor calidad y margen"
    CommercialRole.COMPLEMENT -> "Se vende junto con otro"
    CommercialRole.CLEARANCE -> "Para sacar el inventario"
    else -> ""
}

/** "40" / "37.5": sin decimales cuando son exactos. */
fun percentInput(value: Double): String =
    if (value == kotlin.math.floor(value)) value.toLong().toString() else "%.1f".format(java.util.Locale.US, value)

/** Texto del margen que escribió el dueño → número; vacío = sin margen propio (null). `Double.NaN` si no es un número válido. */
fun parsePercentInput(text: String): Double? {
    val clean = text.trim().replace("%", "")
    if (clean.isEmpty()) return null
    return clean.toDoubleOrNull()?.takeIf { it.isFinite() } ?: Double.NaN
}
