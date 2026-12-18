package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.Serializable

// ---------- Proveedores ----------

@Serializable
data class Supplier(
    val id: Int,
    val name: String,
    val legalName: String? = null,
    val country: String? = null,
    val contact: String? = null,
    val notes: String? = null,
    val isActive: Boolean = true,
    val purchaseCount: Int = 0
)

@Serializable
data class SupplierSaveRequest(
    val name: String,
    val legalName: String? = null,
    val country: String? = null,
    val contact: String? = null,
    val notes: String? = null,
    val isActive: Boolean = true
)

// ---------- Compras ----------

/** Estados de una compra tal como los guarda el servidor (sin acentos). */
object PurchaseStatus {
    const val IN_TRANSIT = "EnCamino"
    const val RECEIVED = "Recibida"
    const val CANCELLED = "Cancelada"
}

/** Cómo se vende lo que se compra. */
val PURCHASE_UNITS: List<String> = listOf("Set", "Kit", "Pieza")

/** Conceptos que explican el total pagado (el servidor los guarda sin acentos). */
val COST_COMPONENT_KINDS: List<Pair<String, String>> = listOf(
    "Envio" to "Envío",
    "Comision" to "Comisión",
    "Impuestos" to "Impuestos",
    "Financiamiento" to "Financiamiento",
    "Otro" to "Otro"
)

fun costComponentLabel(kind: String): String =
    COST_COMPONENT_KINDS.firstOrNull { it.first == kind }?.second ?: kind

@Serializable
data class PurchaseSummary(
    val id: Int,
    val supplierId: Int,
    val supplierName: String = "",
    val reference: String? = null,
    val purchaseDate: String,
    val status: String,
    val receivedDate: String? = null,
    val totalPaidMxn: Double = 0.0,
    val pieces: Int = 0,
    val lineCount: Int = 0
)

@Serializable
data class PurchaseLine(
    val id: Int = 0,
    val productId: Int,
    val productName: String = "",
    val productBulbTypeId: Int? = null,
    val variantName: String? = null,
    val supplierModel: String? = null,
    val description: String? = null,
    val unitOfMeasure: String = "Set",
    val quantity: Int,
    val unitPriceUsd: Double = 0.0,
    val manualUnitCostMxn: Double? = null,
    /** Costo por pieza con todos sus decimales: en pantalla se muestra a 2. */
    val unitCostMxn: Double = 0.0,
    val lineTotalMxn: Double = 0.0,
    val shareOfMerchandise: Double = 0.0,
    val inventoryLotId: Int? = null
)

@Serializable
data class CostComponent(
    val id: Int = 0,
    val kind: String,
    val description: String? = null,
    val amountUsd: Double? = null,
    val amountMxn: Double = 0.0
)

@Serializable
data class PurchaseDetail(
    val id: Int = 0,
    val supplierId: Int,
    val supplierName: String = "",
    val reference: String? = null,
    val paymentReference: String? = null,
    val paymentMethod: String? = null,
    val purchaseDate: String,
    val status: String = PurchaseStatus.IN_TRANSIT,
    val receivedDate: String? = null,
    val exchangeRate: Double? = null,
    val totalPaidMxn: Double = 0.0,
    val notes: String? = null,
    val pieces: Int = 0,
    val merchandiseUsd: Double = 0.0,
    val merchandiseMxn: Double? = null,
    val componentsMxn: Double = 0.0,
    val explainedMxn: Double? = null,
    /** Lo que todavía no sabes a qué corresponde (nulo si falta el tipo de cambio). */
    val unexplainedMxn: Double? = null,
    val totalAllocatedMxn: Double = 0.0,
    val lines: List<PurchaseLine> = emptyList(),
    val costComponents: List<CostComponent> = emptyList()
)

@Serializable
data class PurchaseLineSaveRequest(
    val id: Int? = null,
    val productId: Int,
    val productBulbTypeId: Int? = null,
    val supplierModel: String? = null,
    val description: String? = null,
    val unitOfMeasure: String,
    val quantity: Int,
    val unitPriceUsd: Double,
    val manualUnitCostMxn: Double? = null
)

@Serializable
data class CostComponentSaveRequest(
    val kind: String,
    val description: String? = null,
    val amountUsd: Double? = null,
    val amountMxn: Double? = null
)

@Serializable
data class PurchaseSaveRequest(
    val supplierId: Int,
    val reference: String? = null,
    val paymentReference: String? = null,
    val paymentMethod: String? = null,
    val purchaseDate: String,
    val receivedDate: String? = null,
    val exchangeRate: Double? = null,
    val totalPaidMxn: Double,
    val notes: String? = null,
    val lines: List<PurchaseLineSaveRequest>,
    val costComponents: List<CostComponentSaveRequest>
)

@Serializable
data class PurchaseReceiveRequest(val receivedDate: String? = null)

@Serializable
data class ChangeLogEntry(
    val id: Long,
    val entityType: String = "",
    val entityId: Int = 0,
    val action: String = "",
    val summary: String = "",
    val createdAt: String = ""
)

// ---------- Categorías y medidas ----------

@Serializable
data class CategoryAdmin(
    val id: Int,
    val name: String,
    val slug: String = "",
    val description: String? = null,
    val sortOrder: Int? = null,
    val isActive: Boolean = true,
    val productCount: Int = 0
)

@Serializable
data class CategorySaveRequest(
    val name: String,
    val slug: String? = null,
    val description: String? = null,
    val sortOrder: Int? = null,
    val isActive: Boolean = true
)

@Serializable
data class BulbTypeAdmin(
    val id: Int,
    val name: String,
    val isActive: Boolean = true,
    val productCount: Int = 0
)

@Serializable
data class BulbTypeSaveRequest(
    val name: String,
    val isActive: Boolean = true
)
