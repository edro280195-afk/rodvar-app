package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------- financiamiento y capital recuperado

/** Cómo va una mensualidad frente a hoy. El servidor manda el estado ya calculado. */
object InstallmentStatus {
    const val PAID = "Pagada"
    const val OVERDUE = "Vencida"
    const val SOON = "Proxima"
    const val PENDING = "Pendiente"
    const val NO_DATE = "SinFecha"
}

/** En qué punto va la recuperación de lo que se pagó por una compra. */
object RecoveryStatus {
    const val NOT_RECEIVED = "NoRecibida"
    const val NO_SALES = "SinVentas"
    const val RECOVERED = "Recuperado"
    const val PROJECTED = "Proyectado"
    const val NOT_ENOUGH = "NoAlcanza"
}

@Serializable
data class FinancingAlert(
    val severity: String,
    val code: String,
    val purchaseId: Int,
    val message: String
)

/** Una mensualidad: lo programado, lo pagado y cómo va. Las fechas son `yyyy-MM-dd`. */
@Serializable
data class PurchaseInstallment(
    val id: Int = 0,
    val number: Int,
    val dueDate: String? = null,
    val amountMxn: Double,
    val paidOn: String? = null,
    val paidAmountMxn: Double? = null,
    val notes: String? = null,
    val status: String,
    val daysToDue: Int? = null,
    /** Lo cobrado de las piezas de esta compra ya alcanza para pagarla (junto con las anteriores). */
    val coveredByRecovered: Boolean = false
) {
    val isPaid: Boolean get() = paidOn != null
}

@Serializable
data class FinancingPlan(
    val months: Int,
    val firstDueDate: String? = null,
    val interestMxn: Double = 0.0,
    val notes: String? = null,
    val planTotalMxn: Double,
    val paidMxn: Double = 0.0,
    val pendingMxn: Double = 0.0,
    val installmentsPaid: Int = 0,
    /** Lo que suman las mensualidades menos (total pagado + interés). Cercano a 0 si cuadran. */
    val differenceMxn: Double = 0.0,
    val overdueCount: Int = 0,
    val nextDueDate: String? = null,
    val nextDueAmountMxn: Double? = null,
    val installments: List<PurchaseInstallment> = emptyList()
)

@Serializable
data class RecoveryLine(
    val purchaseLineId: Int,
    val productId: Int,
    val productName: String,
    val variantName: String? = null,
    val supplierModel: String? = null,
    val unit: String = "Set",
    val ordered: Int = 0,
    val received: Int = 0,
    val sold: Int = 0,
    val otherOut: Int = 0,
    val remaining: Int = 0,
    val unitCostMxn: Double = 0.0,
    val collectedMxn: Double = 0.0,
    val listPriceMxn: Double? = null
)

/** Cuánto de lo pagado por la compra ya se recuperó con ventas de sus propias piezas. */
@Serializable
data class CapitalRecovery(
    val investedMxn: Double,
    val recoveredMxn: Double = 0.0,
    val recoveredPercent: Double? = null,
    val missingMxn: Double = 0.0,
    val profitSoFarMxn: Double = 0.0,
    /** Cobrado de este lote menos lo ya pagado a la tarjeta. */
    val cashPositionMxn: Double = 0.0,
    val piecesReceived: Int = 0,
    val piecesSold: Int = 0,
    val piecesOtherOut: Int = 0,
    val piecesToSell: Int = 0,
    val averagePerPieceMxn: Double? = null,
    val remainingListValueMxn: Double? = null,
    val excludedKitUnits: Int = 0,
    val projectedProfitMxn: Double? = null,
    val recoveredOn: String? = null,
    val status: String = RecoveryStatus.NOT_RECEIVED,
    val piecesNeeded: Int? = null,
    val estimatedDate: String? = null,
    val pacePerWeek: Double? = null,
    val message: String = "",
    val lines: List<RecoveryLine> = emptyList()
)

/** Una compra en la lista general. */
@Serializable
data class FinancingPurchaseSummary(
    val purchaseId: Int,
    val reference: String? = null,
    val supplierName: String = "",
    val paymentMethod: String? = null,
    val purchaseDate: String,
    val receivedDate: String? = null,
    val status: String,
    val investedMxn: Double,
    val recoveredMxn: Double = 0.0,
    val recoveredPercent: Double? = null,
    val piecesReceived: Int = 0,
    val piecesSold: Int = 0,
    val piecesToSell: Int = 0,
    val recoveryStatus: String = RecoveryStatus.NOT_RECEIVED,
    val estimatedDate: String? = null,
    val hasPlan: Boolean = false,
    val months: Int = 0,
    val installmentsPaid: Int = 0,
    val planTotalMxn: Double = 0.0,
    val paidMxn: Double = 0.0,
    val pendingMxn: Double = 0.0,
    val overdueCount: Int = 0,
    val nextDueDate: String? = null,
    val nextDueAmountMxn: Double? = null,
    val topSeverity: String? = null
) {
    val title: String get() = reference?.takeIf { it.isNotBlank() } ?: "Compra #$purchaseId"
}

@Serializable
data class FinancingOverview(
    val today: String,
    val investedMxn: Double = 0.0,
    val recoveredMxn: Double = 0.0,
    val recoveredPercent: Double? = null,
    val planTotalMxn: Double = 0.0,
    val paidMxn: Double = 0.0,
    val pendingMxn: Double = 0.0,
    val overdueCount: Int = 0,
    val nextDueDate: String? = null,
    val nextDueAmountMxn: Double? = null,
    val highAlerts: Int = 0,
    val mediumAlerts: Int = 0,
    val infoAlerts: Int = 0,
    val alerts: List<FinancingAlert> = emptyList(),
    val purchases: List<FinancingPurchaseSummary> = emptyList()
)

/** Una compra completa: resumen, plan de pagos (si hay), recuperación y avisos. */
@Serializable
data class FinancingDetail(
    val summary: FinancingPurchaseSummary,
    val totalPaidMxn: Double = 0.0,
    val plan: FinancingPlan? = null,
    val recovery: CapitalRecovery,
    val alerts: List<FinancingAlert> = emptyList()
)

/** Cómo quedarían las mensualidades con lo capturado, sin guardarlo. */
@Serializable
data class FinancingPreview(
    val totalPaidMxn: Double = 0.0,
    val planTotalMxn: Double = 0.0,
    val installments: List<PurchaseInstallment> = emptyList()
)

// Los campos van siempre completos (sin valores por omisión) para que se envíen tal cual, también el `false` y el 0.
@Serializable
data class SaveFinancingRequest(
    val months: Int,
    val firstDueDate: String?,
    val interestMxn: Double,
    val notes: String?,
    val regenerate: Boolean
)

@Serializable
data class SaveInstallmentRequest(
    val amountMxn: Double,
    val dueDate: String?,
    val notes: String?
)

@Serializable
data class PayInstallmentRequest(
    val paidOn: String?,
    val paidAmountMxn: Double?
)
