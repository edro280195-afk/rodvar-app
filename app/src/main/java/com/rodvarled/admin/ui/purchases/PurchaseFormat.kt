package com.rodvarled.admin.ui.purchases

import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.data.remote.dto.PurchaseStatus
import com.rodvarled.admin.ui.components.Tone
import java.time.LocalDate
import java.util.Locale

/** Costo por pieza siempre con centavos: "$184.90". Por dentro el costo guarda más decimales; aquí solo se muestra. */
fun formatCost(value: Double): String = "\$" + "%,.2f".format(Locale.US, ChargeMath.round2(value))

/** Dólares de la factura del proveedor: "US$6.80". */
fun formatUsd(value: Double): String = "US\$" + "%,.2f".format(Locale.US, value)

fun purchaseStatusLabel(status: String): String = when (status) {
    PurchaseStatus.IN_TRANSIT -> "En camino"
    PurchaseStatus.RECEIVED -> "Recibida"
    PurchaseStatus.CANCELLED -> "Cancelada"
    else -> status
}

fun purchaseStatusTone(status: String): Tone = when (status) {
    PurchaseStatus.IN_TRANSIT -> Tone.Amber
    PurchaseStatus.RECEIVED -> Tone.Green
    else -> Tone.Gray
}

/** Hoy como lo espera el servidor ("2026-12-18"). */
fun todayIso(): String = LocalDate.now().toString()

/** "5 Set", "1 Kit", "3 Pieza": la cantidad con su unidad de compra. */
fun quantityWithUnit(quantity: Int, unit: String): String = "$quantity $unit"
