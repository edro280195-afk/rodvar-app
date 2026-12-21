package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------- reposición e indicadores

/** Qué tan urgente es reponer una medida. El servidor manda el estado ya calculado. */
object ReplenishmentStatus {
    const val OUT_OF_STOCK = "Agotado"
    const val OUT_OF_STOCK_ARRIVING = "AgotadoLlega"
    const val ORDER_NOW = "PedirYa"
    const val ORDER_SOON = "Pedir"
    const val GOOD = "Bien"
    const val OVERSTOCK = "Sobra"
    const val STALLED = "Parado"
    const val NO_DATA = "SinDatos"
    const val NOT_REPLENISHED = "NoSeRepone"
}

/** De dónde sale el plazo de entrega con el que se calcula. */
object LeadTimeSource {
    const val CUSTOM = "Tuyo"
    const val MEASURED = "Medido"
    const val PROVISIONAL = "Provisional"
}

/** Plazo de entrega y colchón generales (ya resueltos) y lo que el dueño capturó, si algo. */
@Serializable
data class ReplenishmentSettings(
    val leadTimeDays: Int,
    val leadTimeSource: String = LeadTimeSource.PROVISIONAL,
    val customLeadTimeDays: Int? = null,
    val measuredLeadTimeDays: Int? = null,
    val measuredPurchases: Int = 0,
    val bufferDays: Int,
    val customBufferDays: Int? = null,
    val targetDays: Int
)

/** Una medida (o un producto sin medidas) con su ritmo de venta, cuánto dura y cuánto conviene pedir. */
@Serializable
data class ReplenishmentRow(
    val productId: Int,
    val productBulbTypeId: Int? = null,
    val measureName: String? = null,
    val stock: Int = 0,
    val incoming: Int = 0,
    val expectedArrival: String? = null,
    val sold30: Int = 0,
    val sold90: Int = 0,
    val pacePerWeek: Double = 0.0,
    val coverDays: Int? = null,
    val coverDaysWithIncoming: Int? = null,
    val stockoutDate: String? = null,
    val minPieces: Int? = null,
    val targetPieces: Int = 0,
    val suggestedPieces: Int = 0,
    val status: String,
    val severity: String? = null,
    val message: String = "",
    val leadTimeDays: Int = 0,
    val bufferDays: Int = 0,
    val salesMayBeLimited: Boolean = false,
    val unitCostMxn: Double? = null,
    val costSource: String? = null,
    val listPriceMxn: Double? = null,
    val estimatedCostMxn: Double? = null,
    val listValueMxn: Double? = null
) {
    /** Identifica la fila para las cantidades que el dueño ajusta en pantalla. */
    val key: String get() = "$productId:${productBulbTypeId ?: 0}"
}

@Serializable
data class ReplenishmentProduct(
    val productId: Int,
    val productName: String,
    val isActive: Boolean = true,
    val isReplenished: Boolean = true,
    val customLeadTimeDays: Int? = null,
    val customBufferDays: Int? = null,
    val effectiveLeadTimeDays: Int = 0,
    val effectiveBufferDays: Int = 0,
    val notes: String? = null,
    val status: String,
    val severity: String? = null,
    val stock: Int = 0,
    val incoming: Int = 0,
    val suggestedPieces: Int = 0,
    val estimatedCostMxn: Double? = null,
    val unknownCostPieces: Int = 0,
    val rows: List<ReplenishmentRow> = emptyList()
)

@Serializable
data class ReplenishmentAlert(
    val severity: String,
    val code: String,
    val productId: Int? = null,
    val message: String
)

@Serializable
data class ReplenishmentOverview(
    val today: String? = null,
    val settings: ReplenishmentSettings,
    val urgentCount: Int = 0,
    val soonCount: Int = 0,
    val suggestedPieces: Int = 0,
    val estimatedCostMxn: Double = 0.0,
    val unknownCostPieces: Int = 0,
    val listValueMxn: Double = 0.0,
    val expectedProfitMxn: Double = 0.0,
    val kitsInTransit: Int = 0,
    val investedMxn: Double = 0.0,
    val recoveredMxn: Double = 0.0,
    val pendingToPayMxn: Double = 0.0,
    val alerts: List<ReplenishmentAlert> = emptyList(),
    val products: List<ReplenishmentProduct> = emptyList()
)

/** Plazo y colchón generales; null = automático. Sin valores por omisión para que siempre viajen (null se omite). */
@Serializable
data class SaveReplenishmentSettingsRequest(
    val leadTimeDays: Int?,
    val bufferDays: Int?
)

/** Lo que el dueño decide de un producto; null en los tiempos = usa lo general. */
@Serializable
data class SaveProductReplenishmentRequest(
    val isReplenished: Boolean,
    val leadTimeDays: Int?,
    val bufferDays: Int?,
    val notes: String?
)

// ---------------------------------------------------------------------- indicadores

@Serializable
data class PeriodSummary(
    val installations: Int = 0,
    val pieces: Int = 0,
    val revenueMxn: Double = 0.0,
    val costMxn: Double = 0.0,
    val profitMxn: Double = 0.0,
    val marginPercent: Double? = null,
    val averageTicketMxn: Double? = null,
    val installationsWithoutCost: Int = 0
)

@Serializable
data class IndicatorProduct(
    val productId: Int,
    val productName: String,
    val pieces: Int = 0,
    val revenueMxn: Double = 0.0,
    val costMxn: Double = 0.0,
    val profitMxn: Double = 0.0,
    val marginPercent: Double? = null,
    val uncostedPieces: Int = 0
)

@Serializable
data class StalledStock(
    val productId: Int,
    val productName: String,
    val measureName: String? = null,
    val stock: Int = 0,
    val valueMxn: Double? = null,
    val daysSinceLastSale: Int? = null
)

@Serializable
data class OutOfStockItem(
    val productId: Int,
    val productName: String,
    val measureName: String? = null,
    val sold30: Int = 0,
    val sold90: Int = 0,
    val incoming: Int = 0
)

@Serializable
data class IndicatorAlert(
    val severity: String,
    val code: String,
    val message: String
)

@Serializable
data class Indicators(
    val windowDays: Int = 30,
    val current: PeriodSummary = PeriodSummary(),
    val previous: PeriodSummary = PeriodSummary(),
    val revenueChangePercent: Double? = null,
    val profitChangePercent: Double? = null,
    val piecesChangePercent: Double? = null,
    val inventoryPieces: Int = 0,
    val inventoryCapitalMxn: Double = 0.0,
    val stalledPieces: Int = 0,
    val stalledValueMxn: Double = 0.0,
    val investedMxn: Double = 0.0,
    val recoveredMxn: Double = 0.0,
    val recoveredPercent: Double? = null,
    val pendingToPayMxn: Double = 0.0,
    val overdueInstallments: Int = 0,
    val nextDueDate: String? = null,
    val nextDueAmountMxn: Double? = null,
    val outOfStockCount: Int = 0,
    val urgentCount: Int = 0,
    val soonCount: Int = 0,
    val suggestedPieces: Int = 0,
    val estimatedOrderCostMxn: Double = 0.0,
    val topProducts: List<IndicatorProduct> = emptyList(),
    val stalled: List<StalledStock> = emptyList(),
    val outOfStock: List<OutOfStockItem> = emptyList(),
    val alerts: List<IndicatorAlert> = emptyList()
)
