package com.rodvarled.admin.ui.warranties

import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.parseServerDay
import java.time.LocalDate

/** Cómo está una garantía, en una sola palabra. Anulada pesa más que vencida, y vencida más que la firma. */
enum class WarrantyState(val label: String, val tone: Tone) {
    Voided("Anulada", Tone.Red),
    Expired("Vencida", Tone.Gray),
    Unsigned("Falta firma", Tone.Amber),
    Signed("Firmada", Tone.Green)
}

fun warrantyState(isActive: Boolean, isSigned: Boolean, warrantyEnd: String, today: LocalDate = LocalDate.now()): WarrantyState = when {
    !isActive -> WarrantyState.Voided
    parseServerDay(warrantyEnd)?.isBefore(today) == true -> WarrantyState.Expired
    !isSigned -> WarrantyState.Unsigned
    else -> WarrantyState.Signed
}
