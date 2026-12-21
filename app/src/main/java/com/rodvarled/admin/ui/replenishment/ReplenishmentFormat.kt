package com.rodvarled.admin.ui.replenishment

import com.rodvarled.admin.data.remote.dto.LeadTimeSource
import com.rodvarled.admin.data.remote.dto.ReplenishmentProduct
import com.rodvarled.admin.data.remote.dto.ReplenishmentRow
import com.rodvarled.admin.data.remote.dto.ReplenishmentSettings
import com.rodvarled.admin.data.remote.dto.ReplenishmentStatus
import com.rodvarled.admin.ui.components.Tone
import java.util.Locale

/** Color de cada estado: rojo pide ya, ámbar pide pronto, verde bien, azul de sobra o parado. */
fun replenishmentTone(status: String): Tone = when (status) {
    ReplenishmentStatus.OUT_OF_STOCK, ReplenishmentStatus.ORDER_NOW -> Tone.Red
    ReplenishmentStatus.OUT_OF_STOCK_ARRIVING, ReplenishmentStatus.ORDER_SOON -> Tone.Amber
    ReplenishmentStatus.GOOD -> Tone.Green
    ReplenishmentStatus.OVERSTOCK, ReplenishmentStatus.STALLED -> Tone.Blue
    else -> Tone.Gray
}

fun replenishmentLabel(status: String): String = when (status) {
    ReplenishmentStatus.OUT_OF_STOCK -> "Agotado"
    ReplenishmentStatus.OUT_OF_STOCK_ARRIVING -> "Agotado, viene"
    ReplenishmentStatus.ORDER_NOW -> "Pide ya"
    ReplenishmentStatus.ORDER_SOON -> "Pide pronto"
    ReplenishmentStatus.GOOD -> "Bien"
    ReplenishmentStatus.OVERSTOCK -> "Te sobra"
    ReplenishmentStatus.STALLED -> "Parado"
    ReplenishmentStatus.NO_DATA -> "Sin datos"
    else -> "No se repone"
}

/** "21 días · provisional", "10 días · medido en 1 compra", "35 días · tuyo". */
fun leadTimeText(settings: ReplenishmentSettings): String = when (settings.leadTimeSource) {
    LeadTimeSource.CUSTOM -> "${days(settings.leadTimeDays)} · tuyo"
    LeadTimeSource.MEASURED -> "${days(settings.leadTimeDays)} · medido en ${settings.measuredPurchases} compra${if (settings.measuredPurchases == 1) "" else "s"}"
    else -> "${days(settings.leadTimeDays)} · provisional"
}

fun days(count: Int): String = if (count == 1) "1 día" else "$count días"

/** Lo que dura lo que hay: "unos 17 días", "se acaba hoy" o "sin ritmo de venta". */
fun coverText(row: ReplenishmentRow): String {
    val days = row.coverDays ?: return "sin ritmo de venta"
    return when {
        row.stock <= 0 -> "sin existencia"
        days <= 0 -> "se acaba hoy"
        days == 1 -> "dura 1 día"
        else -> "dura unos $days días"
    }
}

/** Línea de cifras de una medida: "Hay 1 · vienen 5 · vendes 2.4 por semana · dura unos 4 días". */
fun rowFacts(row: ReplenishmentRow): String {
    val parts = mutableListOf("Hay ${row.stock}")
    if (row.incoming > 0) parts += "vienen ${row.incoming}"
    if (row.pacePerWeek > 0.0) {
        parts += "vendes ${String.format(Locale.US, "%.1f", row.pacePerWeek)} por semana"
        // Con existencia en cero "Hay 0" ya lo dice; lo que dura solo importa si hay algo en el estante.
        if (row.stock > 0) parts += coverText(row)
    } else if (row.sold90 > 0) {
        parts += "${row.sold90} vendida${if (row.sold90 == 1) "" else "s"} en 90 días"
    }
    return parts.joinToString(" · ")
}

/** "+144.4 %" / "−50.0 %"; vacío si no hay con qué comparar. */
fun signedPercent(value: Double?): String? = when {
    value == null -> null
    value < 0 -> "−" + String.format(Locale.US, "%.0f", -value) + " %"
    else -> "+" + String.format(Locale.US, "%.0f", value) + " %"
}

/** Totales de lo que se va a pedir, con las cantidades que el dueño dejó (sugeridas o ajustadas). */
data class OrderTotals(
    val pieces: Int,
    val estimatedCostMxn: Double,
    /** Piezas a pedir que no tienen costo conocido: no entran al costo estimado. */
    val unknownCostPieces: Int,
    val listValueMxn: Double,
    /** Ganancia posible, solo de lo que tiene costo y precio. */
    val expectedProfitMxn: Double
)

fun orderTotals(rows: List<ReplenishmentRow>, quantityOf: (ReplenishmentRow) -> Int): OrderTotals {
    var pieces = 0
    var cost = 0.0
    var unknown = 0
    var list = 0.0
    var profit = 0.0
    for (row in rows) {
        val quantity = quantityOf(row)
        if (quantity <= 0) continue
        pieces += quantity
        val unitCost = row.unitCostMxn
        val price = row.listPriceMxn
        if (unitCost != null) cost += unitCost * quantity else unknown += quantity
        if (price != null) list += price * quantity
        if (unitCost != null && price != null) profit += (price - unitCost) * quantity
    }
    return OrderTotals(pieces, cost, unknown, list, profit)
}

/**
 * La lista para mandar a quien surte: una línea por producto con sus medidas y cantidades, sin costos ni precios.
 * Solo entran las medidas con cantidad mayor que cero.
 */
fun orderText(products: List<ReplenishmentProduct>, dateText: String, quantityOf: (ReplenishmentRow) -> Int): String {
    val lines = mutableListOf<String>()
    var total = 0
    for (product in products) {
        val parts = product.rows
            .map { it to quantityOf(it) }
            .filter { (_, quantity) -> quantity > 0 }
        if (parts.isEmpty()) continue
        total += parts.sumOf { it.second }
        val detail = parts.joinToString(", ") { (row, quantity) ->
            if (row.measureName.isNullOrBlank()) "$quantity" else "${row.measureName} × $quantity"
        }
        lines += "• ${product.productName}: $detail"
    }
    if (lines.isEmpty()) return ""
    return buildString {
        appendLine("Pedido sugerido — $dateText")
        lines.forEach { appendLine(it) }
        append("Total: $total pieza${if (total == 1) "" else "s"}")
    }
}

/** Tope de piezas por medida en una captura a mano (evita un dedo pegado en el botón). */
const val MaxOrderPieces = 9999

/**
 * Cambia la cantidad a pedir de una medida. Si queda igual a lo sugerido ya no cuenta como ajuste del dueño,
 * así "Volver a lo sugerido" solo aparece cuando de verdad hay algo cambiado.
 */
fun adjustQuantity(adjusted: Map<String, Int>, row: ReplenishmentRow, delta: Int): Map<String, Int> {
    val current = adjusted[row.key] ?: row.suggestedPieces
    val next = (current + delta).coerceIn(0, MaxOrderPieces)
    val map = adjusted.toMutableMap()
    if (next == row.suggestedPieces) map.remove(row.key) else map[row.key] = next
    return map
}

/** Texto de un número de días escrito por el dueño → entero; vacío = null (usa lo general); inválido = -1. */
fun parseDaysInput(text: String): Int? {
    val clean = text.trim()
    if (clean.isEmpty()) return null
    return clean.toIntOrNull() ?: -1
}
