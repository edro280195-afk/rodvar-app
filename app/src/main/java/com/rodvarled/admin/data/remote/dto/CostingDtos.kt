package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------- costos por corregir

/** De dónde salió el costo de una venta (se guarda en cada renglón vendido). */
object CostSource {
    const val LOT = "Lote"
    const val QR = "QR"
    const val CATALOG = "Catalogo"
    const val MIXED = "Mixto"
    const val ESTIMATED = "Estimado"
    const val MANUAL = "Manual"
    const val NONE = "SinCosto"
}

@Serializable
data class PendingCostItem(
    val itemId: Int,
    val installationId: Int,
    val folio: String,
    val installedAt: String,
    val quantity: Int,
    val unitPrice: Double,
    val unitCostMxn: Double = 0.0,
    val costSource: String? = null
)

@Serializable
data class PendingCostGroup(
    val productId: Int,
    val productName: String,
    val productBulbTypeId: Int? = null,
    val bulbTypeName: String? = null,
    val itemCount: Int,
    val quantity: Int,
    val salesAmount: Double,
    val firstSaleDate: String,
    val lastSaleDate: String,
    val currentUnitCostMxn: Double = 0.0,
    val suggestedUnitCostMxn: Double? = null,
    val suggestionSource: String? = null,
    val items: List<PendingCostItem> = emptyList()
) {
    /** Llave estable para guardar lo que se va capturando en cada grupo. */
    val key: String get() = "$productId/${productBulbTypeId ?: 0}"

    val title: String get() = if (bulbTypeName.isNullOrBlank()) productName else "$productName · $bulbTypeName"
}

@Serializable
data class PendingCostsResponse(
    val estimated: Boolean = false,
    val itemCount: Int = 0,
    val quantity: Int = 0,
    val salesAmount: Double = 0.0,
    val groups: List<PendingCostGroup> = emptyList()
)

@Serializable
data class ApplyCostRequest(
    val productId: Int,
    val productBulbTypeId: Int? = null,
    val unitCostMxn: Double,
    val isEstimate: Boolean = true,
    val itemIds: List<Int>? = null,
    val note: String? = null
)

@Serializable
data class SetItemCostRequest(
    val unitCostMxn: Double,
    val isEstimate: Boolean = false,
    val note: String? = null
)

@Serializable
data class CostCorrectionResult(
    val updatedItems: Int = 0,
    val updatedQuantity: Int = 0,
    val unitCostMxn: Double = 0.0,
    val costSource: String = "",
    val affectedInstallations: Int = 0
)

// ---------------------------------------------------------------------- rentabilidad

@Serializable
data class ProfitabilityLine(
    val productId: Int,
    val productName: String,
    val productBulbTypeId: Int? = null,
    val bulbTypeName: String? = null,
    val quantity: Int = 0,
    val salesAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val confirmedSalesAmount: Double = 0.0,
    val confirmedCostAmount: Double = 0.0,
    val estimatedSalesAmount: Double = 0.0,
    val estimatedCostAmount: Double = 0.0,
    val missingCostSalesAmount: Double = 0.0,
    val missingCostQuantity: Int = 0,
    val costedSalesAmount: Double = 0.0,
    val costedCostAmount: Double = 0.0,
    val profitAmount: Double = 0.0,
    val marginPercent: Double? = null,
    val profitPerPiece: Double? = null,
    val costCoveragePercent: Double = 100.0,
    val warrantyProductCostAmount: Double = 0.0,
    val netProfitAmount: Double = 0.0,
    val variants: List<ProfitabilityLine>? = null
)

@Serializable
data class ProfitabilityTotals(
    val installationCount: Int = 0,
    val collectedAmount: Double = 0.0,
    val productSalesAmount: Double = 0.0,
    val serviceAndOtherAmount: Double = 0.0,
    val confirmedCostAmount: Double = 0.0,
    val estimatedCostAmount: Double = 0.0,
    val missingCostSalesAmount: Double = 0.0,
    val missingCostQuantity: Int = 0,
    val productProfitAmount: Double = 0.0,
    val warrantyCostAmount: Double = 0.0,
    val warrantyClaimCount: Int = 0,
    val knownProfitAmount: Double = 0.0,
    val isComplete: Boolean = true
)

@Serializable
data class ProfitabilityMonth(
    val month: String,
    val installationCount: Int = 0,
    val collectedAmount: Double = 0.0,
    val knownProfitAmount: Double = 0.0,
    val missingCostSalesAmount: Double = 0.0
)

@Serializable
data class ProfitabilityReport(
    val from: String,
    val to: String,
    val totals: ProfitabilityTotals = ProfitabilityTotals(),
    val products: List<ProfitabilityLine> = emptyList(),
    val months: List<ProfitabilityMonth> = emptyList()
)

// ---------------------------------------------------------------------- valor y antigüedad del inventario

@Serializable
data class InventoryAgingRow(
    val productId: Int,
    val productName: String,
    val isActive: Boolean = true,
    val productBulbTypeId: Int? = null,
    val bulbTypeName: String? = null,
    val stock: Int = 0,
    val knownPieces: Int = 0,
    val unknownPieces: Int = 0,
    val phantomPieces: Int = 0,
    val qrAvailable: Int = 0,
    val lotsAvailable: Int = 0,
    val knownValueMxn: Double = 0.0,
    val unknownValueEstimatedMxn: Double? = null,
    val averageCostMxn: Double? = null,
    val averageAgeDays: Double? = null,
    val oldestAgeDays: Int? = null,
    val age0To30: Int = 0,
    val age31To60: Int = 0,
    val age61To90: Int = 0,
    val ageOver90: Int = 0,
    val sold30: Int = 0,
    val sold90: Int = 0,
    val lastSaleDate: String? = null,
    val daysOfCover: Int? = null,
    val noSalesIn90Days: Boolean = false,
    val olderThanSlowDays: Boolean = false
) {
    val title: String get() = if (bulbTypeName.isNullOrBlank()) productName else "$productName · $bulbTypeName"
    val key: String get() = "$productId/${productBulbTypeId ?: 0}"

    /** Lo que valen las piezas de esta fila: con lote a su costo y sin lote al costo del catálogo. */
    val capitalMxn: Double get() = knownValueMxn + (unknownValueEstimatedMxn ?: 0.0)
}

@Serializable
data class InventoryAgingTotals(
    val stock: Int = 0,
    val knownPieces: Int = 0,
    val unknownPieces: Int = 0,
    val phantomPieces: Int = 0,
    val knownValueMxn: Double = 0.0,
    val unknownValueEstimatedMxn: Double = 0.0,
    val totalCapitalMxn: Double = 0.0,
    val piecesWithoutSales90: Int = 0,
    val valueWithoutSales90Mxn: Double = 0.0
)

@Serializable
data class InventoryAgingReport(
    val asOf: String,
    val slowDays: Int = 90,
    val totals: InventoryAgingTotals = InventoryAgingTotals(),
    val rows: List<InventoryAgingRow> = emptyList()
)

// ---------------------------------------------------------------------- cuadrar lotes

@Serializable
data class TrimLotsRequest(
    val productId: Int,
    val productBulbTypeId: Int? = null
)

@Serializable
data class OpeningLotRequest(
    val productId: Int,
    val productBulbTypeId: Int? = null,
    val quantity: Int,
    val unitCostMxn: Double,
    val receivedDate: String? = null,
    val isEstimate: Boolean = true,
    val note: String? = null
)

@Serializable
data class LotRegularizationResult(
    val pieces: Int = 0,
    val remainingExcessFromQr: Int = 0,
    val lotId: Int? = null,
    val message: String = ""
)
