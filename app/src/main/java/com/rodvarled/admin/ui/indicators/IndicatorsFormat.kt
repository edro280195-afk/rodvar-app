package com.rodvarled.admin.ui.indicators

import com.rodvarled.admin.data.remote.dto.Indicators
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.replenishment.signedPercent

/** Color del cambio frente al periodo anterior: verde si mejoró, rojo si empeoró, gris si no hay con qué comparar. */
fun changeTone(change: Double?): Tone = when {
    change == null -> Tone.Gray
    change > 0.0 -> Tone.Green
    change < 0.0 -> Tone.Red
    else -> Tone.Gray
}

/** "+144 % vs. antes"; sin cambio posible (antes en cero): "sin con qué comparar". */
fun changeText(change: Double?): String = signedPercent(change)?.let { "$it vs. antes" } ?: "sin con qué comparar"

fun windowLabel(days: Int): String = "$days días"

/** Pone en palabras de qué fechas habla la comparación: "los últimos 30 días contra los 30 anteriores". */
fun comparisonText(days: Int): String = "Los últimos $days días contra los $days anteriores."

/** Cuánto dejó cada peso cobrado, o "—" si no se cobró nada. */
fun marginText(marginPercent: Double?): String = if (marginPercent == null) "—" else formatPercent(marginPercent)

/** Puntos de margen que subió o bajó (positivo = subió); nulo si algún periodo no tiene margen. */
fun marginPointsChange(indicators: Indicators): Double? {
    val now = indicators.current.marginPercent ?: return null
    val before = indicators.previous.marginPercent ?: return null
    return now - before
}

/** "Mensualidad de $8,563 el 10 de enero", o nada si no hay plan con pagos pendientes. */
fun nextPaymentText(indicators: Indicators, dateText: (String?) -> String): String? {
    val date = indicators.nextDueDate ?: return null
    val amount = indicators.nextDueAmountMxn ?: return "Próxima mensualidad: ${dateText(date)}"
    return "Próxima mensualidad: ${formatMoney(amount)} el ${dateText(date)}"
}
