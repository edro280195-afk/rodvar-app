package com.rodvarled.admin.ui.costing

import com.rodvarled.admin.data.remote.dto.CostSource
import com.rodvarled.admin.ui.components.Tone
import java.util.Locale

/** "69.3%". Sin dato (nada tiene costo todavía) se muestra una raya. */
fun formatPercent(value: Double?): String = value?.let { "%.1f%%".format(Locale.US, it) } ?: "—"

/** "1 pieza" / "3 piezas". */
fun piecesText(count: Int): String = "$count ${if (count == 1) "pieza" else "piezas"}"

/** Qué quiere decir el origen del costo, en palabras del dueño. */
fun costSourceLabel(source: String?): String = when (source) {
    CostSource.LOT -> "Del lote"
    CostSource.QR -> "De la etiqueta QR"
    CostSource.CATALOG -> "Del catálogo"
    CostSource.MIXED -> "Lote y catálogo"
    CostSource.ESTIMATED -> "Estimado"
    CostSource.MANUAL -> "Confirmado por ti"
    CostSource.NONE, null -> "Sin costo"
    else -> source
}

fun costSourceTone(source: String?): Tone = when (source) {
    CostSource.LOT, CostSource.QR, CostSource.MANUAL -> Tone.Green
    CostSource.CATALOG, CostSource.MIXED, CostSource.ESTIMATED -> Tone.Amber
    else -> Tone.Red
}
